package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Coupon;
import org.example.gaminglounge.Model.Device;
import org.example.gaminglounge.Model.Membership;
import org.example.gaminglounge.Model.Payment;
import org.example.gaminglounge.Model.Reservation;
import org.example.gaminglounge.Model.Room;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Repository.PaymentRepository;
import org.example.gaminglounge.Repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Book a session, pay, add snacks, end visit.
@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final Set<String> PAYMENT_METHODS = Set.of("CASH", "BALANCE_CREDIT");

    private final ReservationRepository reservationRepository;
    private final PaymentRepository paymentRepository;
    private final UserService userService;
    private final DeviceService deviceService;
    private final RoomService roomService;
    private final MembershipService membershipService;
    private final InvoiceService invoiceService;
    private final EmployeeService employeeService;
    private final CouponService couponService;

    public List<Reservation> getReservations(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        List<Reservation> reservations = reservationRepository.findAll();
        if (reservations.isEmpty()) {
            throw new ApiException("Reservations not found");
        }
        return reservations;
    }

    public List<Reservation> getActiveReservations() {
        return reservationRepository.findByReservationStatus("ACTIVE");
    }

    public List<Reservation> getActiveReservationsByUser(Integer userId) {
        userService.findUserById(userId);
        return reservationRepository.findByUserIdAndReservationStatus(userId, "ACTIVE");
    }

    public Map<String, Object> createReservation(Map<String, Object> request) {
        Integer userId = requireInteger(request, "userId");
        LocalDateTime startTime = requireDateTime(request, "startTime");
        LocalDateTime endTime = requireDateTime(request, "endTime");
        Integer deviceId = optionalInteger(request, "deviceId");
        Integer roomId = optionalInteger(request, "roomId");
        String paymentMethod = requireString(request, "paymentMethod").toUpperCase();

        validatePaymentMethod(paymentMethod);
        User user = userService.findUserById(userId);
        validateTimeRange(startTime, endTime);
        validateBookingTarget(deviceId, roomId);

        BigDecimal hourlyRate;
        if (deviceId != null) {
            Device device = deviceService.findDeviceById(deviceId);
            assertAvailable(device.getStatus(), "Device is not available.");
            assertNotBooked(deviceId, null, startTime, endTime, null);
            hourlyRate = device.getHourlyPrice();
        } else {
            Room room = roomService.findRoomById(roomId);
            assertAvailable(room.getStatus(), "Room is not available.");
            assertNotBooked(null, roomId, startTime, endTime, null);
            hourlyRate = room.getHourlyPrice();
        }

        BigDecimal totalHours = calculateHours(startTime, endTime);
        Map<String, Object> pricing = calculatePriceWithMembership(userId, totalHours, hourlyRate);
        BigDecimal subtotal = (BigDecimal) pricing.get("subtotal");
        BigDecimal discountPercent = (BigDecimal) pricing.get("discountPercent");
        Integer membershipId = (Integer) pricing.get("membershipId");
        BigDecimal totalPrice = (BigDecimal) pricing.get("totalPrice");
        BigDecimal discountAmount = (BigDecimal) pricing.get("discountAmount");

        boolean cash = "CASH".equals(paymentMethod);
        String reservationStatus = cash ? "PENDING" : "ACTIVE";
        String paymentStatus = cash ? "PENDING" : "PAID";

        if (!cash) {
            userService.deductBalance(userId, totalPrice);
        }

        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setDeviceId(deviceId);
        reservation.setRoomId(roomId);
        reservation.setStartTime(startTime);
        reservation.setEndTime(endTime);
        reservation.setTotalHours(totalHours);
        reservation.setSubtotalPrice(subtotal);
        reservation.setMembershipDiscountPercent(discountPercent);
        reservation.setTotalPrice(totalPrice);
        reservation.setMembershipId(membershipId);
        reservation.setCouponDiscountPercent(BigDecimal.ZERO);
        reservation.setCouponDiscountAmount(BigDecimal.ZERO);
        reservation.setReservationStatus(reservationStatus);
        reservation.setPaymentMethod(paymentMethod);
        reservation.setCreatedAt(LocalDateTime.now());
        reservation = reservationRepository.save(reservation);

        if (cash) {
            markReserved(deviceId, roomId);
        } else {
            markOccupied(deviceId, roomId);
        }

        Payment payment = new Payment();
        payment.setAmount(totalPrice);
        payment.setPaymentMethod(paymentMethod);
        payment.setPaymentStatus(paymentStatus);
        payment.setTransactionDate(LocalDateTime.now());
        payment.setReservationId(reservation.getId());
        payment.setUserId(userId);
        payment = paymentRepository.save(payment);

        Map<String, Object> invoice = null;
        if (!cash) {
            invoice = invoiceService.createInvoiceWhenPaymentComplete(reservation.getId());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reservation", reservation);
        result.put("payment", payment);
        if (invoice != null) {
            result.put("invoice", invoice.get("invoice"));
            result.put("invoiceEmailStatus", invoice.get("invoiceEmailStatus"));
        }
        result.put("userId", user.getId());
        result.put("bookingType", deviceId != null ? "DEVICE" : "ROOM");
        result.put("subtotalPrice", subtotal);
        result.put("membershipDiscountPercent", discountPercent);
        result.put("discountAmount", discountAmount);
        result.put("membershipApplied", membershipId != null);
        result.put("message", cash
                ? "Reservation is pending until cash payment is confirmed."
                : "Reservation is active. Balance charged. Invoice PDF will be sent when the session ends.");
        Map<String, String> confirmations =
                sendReservationConfirmations(user, reservation, payment, resolveBookingLabel(deviceId, roomId));
        result.put("confirmationWhatsApp", confirmations.get("whatsapp"));
        result.put("confirmationEmail", confirmations.get("email"));
        return result;
    }

    private Map<String, String> sendReservationConfirmations(
            User user, Reservation reservation, Payment payment, String bookingLabel) {
        Map<String, String> out = new LinkedHashMap<>();
        try {
            out.put("whatsapp", userService.sendReservationConfirmationWhatsApp(user, reservation, payment, bookingLabel));
        } catch (ApiException ex) {
            out.put("whatsapp", "failed: " + ex.getMessage());
        }
        try {
            out.put("email", userService.sendReservationConfirmationEmail(user, reservation, payment, bookingLabel));
        } catch (ApiException ex) {
            out.put("email", "failed: " + ex.getMessage());
        }
        return out;
    }

    private String resolveBookingLabel(Integer deviceId, Integer roomId) {
        if (deviceId != null) {
            return "Device: " + deviceService.findDeviceById(deviceId).getDeviceName();
        }
        return "Room: " + roomService.formatBookingLabel(roomService.findRoomById(roomId));
    }

    public Map<String, Object> confirmCashPayment(Integer reservationId, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);

        Reservation reservation = findReservationById(reservationId);
        if (!"CASH".equals(reservation.getPaymentMethod())) {
            throw new ApiException("Only cash reservations can be confirmed with this endpoint.");
        }
        if (!"PENDING".equals(reservation.getReservationStatus())) {
            throw new ApiException("Only pending reservations can be confirmed.");
        }
        Payment payment = requirePayment(reservationId);
        if ("PAID".equals(payment.getPaymentStatus())) {
            throw new ApiException("Payment is already confirmed.");
        }
        payment.setPaymentStatus("PAID");
        payment.setTransactionDate(LocalDateTime.now());
        paymentRepository.save(payment);

        reservation.setReservationStatus("ACTIVE");
        employeeService
                .resolveEmployeeIdForUser(staffUserId)
                .ifPresent(reservation::setCashConfirmedByEmployeeId);
        reservationRepository.save(reservation);
        markOccupied(reservation.getDeviceId(), reservation.getRoomId());

        Map<String, Object> invoice = invoiceService.createInvoiceWhenPaymentComplete(reservationId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reservation", reservation);
        result.put("payment", payment);
        result.put("invoice", invoice.get("invoice"));
        result.put("invoiceEmailStatus", invoice.get("invoiceEmailStatus"));
        result.put("staffUserId", staffUserId);
        result.put("handledByEmployeeId", reservation.getCashConfirmedByEmployeeId());
        result.put(
                "handledByEmployeeName",
                employeeService.formatEmployeeName(reservation.getCashConfirmedByEmployeeId()));
        result.put("message", "Cash payment confirmed. Reservation is now active.");
        Map<String, String> confirmations = sendReservationConfirmations(
                userService.findUserById(reservation.getUserId()),
                reservation,
                payment,
                resolveBookingLabel(reservation.getDeviceId(), reservation.getRoomId()));
        result.put("confirmationWhatsApp", confirmations.get("whatsapp"));
        result.put("confirmationEmail", confirmations.get("email"));
        return result;
    }

    // Apply coupon to the current active session (before end). Marks coupon USED and updates invoice.
    public Map<String, Object> applyCouponToActiveSession(
            Integer reservationId, Integer staffUserId, String couponCode) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Reservation reservation = findReservationById(reservationId);
        if (!"ACTIVE".equals(reservation.getReservationStatus())) {
            throw new ApiException(
                    "Coupon can only be applied to an active session. Confirm cash payment first, and apply before ending the visit.");
        }
        if (reservation.getAppliedCouponId() != null) {
            throw new ApiException("A coupon is already applied to this reservation.");
        }

        Payment payment = paymentRepository.findByReservationId(reservationId);
        if (payment == null || !"PAID".equals(payment.getPaymentStatus())) {
            throw new ApiException("Payment must be complete before applying a coupon.");
        }

        Coupon coupon = couponService.validateForSessionApply(couponCode, reservation.getUserId());
        refreshActiveSessionPricing(reservation);
        assertMeetsMinimumPurchase(reservation, coupon);

        BigDecimal beforeCoupon = reservation.getTotalPrice();
        BigDecimal afterCoupon =
                MembershipService.applyDiscount(beforeCoupon, coupon.getDiscountPercentage());
        BigDecimal couponSavings = beforeCoupon.subtract(afterCoupon).setScale(2, RoundingMode.HALF_UP);

        reservation.setAppliedCouponId(coupon.getId());
        reservation.setCouponDiscountPercent(coupon.getDiscountPercentage());
        reservation.setCouponDiscountAmount(couponSavings);
        reservation.setTotalPrice(afterCoupon);
        reservationRepository.save(reservation);

        couponService.markUsedOnReservation(coupon, reservationId);
        adjustPaymentIfNeeded(reservation, payment, afterCoupon);
        invoiceService.syncInvoiceWithReservation(reservationId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reservation", reservation);
        result.put("coupon", coupon);
        result.put("couponDiscountAmount", couponSavings);
        result.put("sessionTotalAfterCoupon", afterCoupon);
        result.put("message", "Coupon applied. Session total updated; invoice will reflect the discount.");
        return result;
    }

    public Map<String, Object> endSession(Integer reservationId, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Reservation reservation = findReservationById(reservationId);
        if (!"ACTIVE".equals(reservation.getReservationStatus())) {
            throw new ApiException("Only active reservations can be ended.");
        }

        LocalDateTime endTime = LocalDateTime.now();
        BigDecimal totalHours = calculateHours(reservation.getStartTime(), endTime);
        BigDecimal hourlyRate = resolveHourlyRate(reservation);
        Map<String, Object> pricing = applyStoredMembershipDiscount(reservation, totalHours, hourlyRate);
        BigDecimal subtotal = (BigDecimal) pricing.get("subtotal");
        BigDecimal totalPrice = applyStoredCouponDiscount(reservation, (BigDecimal) pricing.get("totalPrice"));

        adjustPaymentIfNeeded(reservation, paymentRepository.findByReservationId(reservationId), totalPrice);

        reservation.setEndTime(endTime);
        reservation.setTotalHours(totalHours);
        reservation.setSubtotalPrice(subtotal);
        reservation.setTotalPrice(totalPrice);
        reservation.setReservationStatus("FINISHED");
        employeeService.resolveEmployeeIdForUser(staffUserId).ifPresent(reservation::setEndedByEmployeeId);
        reservation = reservationRepository.save(reservation);

        userService.addToTotalSpent(reservation.getUserId(), totalPrice);
        markAvailable(reservation.getDeviceId(), reservation.getRoomId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reservation", reservation);
        result.put("endedByEmployeeId", reservation.getEndedByEmployeeId());
        result.put(
                "endedByEmployeeName",
                employeeService.formatEmployeeName(reservation.getEndedByEmployeeId()));
        userService.addLoyaltyPointsForVisit(reservation.getUserId());
        result.putAll(invoiceService.finalizeInvoiceForReservation(reservation.getId()));
        return result;
    }

    public Reservation cancelReservation(Integer reservationId, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Reservation reservation = findReservationById(reservationId);
        if ("FINISHED".equals(reservation.getReservationStatus())
                || "CANCELLED".equals(reservation.getReservationStatus())) {
            throw new ApiException("Reservation cannot be cancelled.");
        }

        Payment payment = paymentRepository.findByReservationId(reservationId);
        if (payment != null
                && "BALANCE_CREDIT".equals(payment.getPaymentMethod())
                && "PAID".equals(payment.getPaymentStatus())) {
            userService.addBalance(reservation.getUserId(), payment.getAmount());
            payment.setPaymentStatus("FAILED");
            paymentRepository.save(payment);
        } else if (payment != null) {
            payment.setPaymentStatus("FAILED");
            paymentRepository.save(payment);
        }

        markAvailable(reservation.getDeviceId(), reservation.getRoomId());
        reservation.setReservationStatus("CANCELLED");
        employeeService.resolveEmployeeIdForUser(staffUserId).ifPresent(reservation::setCancelledByEmployeeId);
        return reservationRepository.save(reservation);
    }

    public void deleteReservation(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Reservation reservation = findReservationById(id);
        if ("ACTIVE".equals(reservation.getReservationStatus())) {
            throw new ApiException("End the active session before deleting the reservation.");
        }
        Payment payment = paymentRepository.findByReservationId(id);
        if (payment != null) {
            paymentRepository.delete(payment);
        }
        if (!"CANCELLED".equals(reservation.getReservationStatus())
                && !"FINISHED".equals(reservation.getReservationStatus())) {
            markAvailable(reservation.getDeviceId(), reservation.getRoomId());
        }
        reservationRepository.delete(reservation);
    }

    public Reservation findReservationById(Integer id) {
        Reservation reservation = reservationRepository.findReservationById(id);
        if (reservation == null) {
            throw new ApiException("Reservation not found");
        }
        return reservation;
    }

    static BigDecimal calculateHours(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes <= 0) {
            throw new ApiException("Session duration must be greater than zero.");
        }
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private void adjustPaymentIfNeeded(Reservation reservation, Payment payment, BigDecimal actualPrice) {
        if (payment == null || !"BALANCE_CREDIT".equals(payment.getPaymentMethod())) {
            return;
        }
        BigDecimal charged = payment.getAmount();
        int cmp = actualPrice.compareTo(charged);
        if (cmp > 0) {
            userService.deductBalance(reservation.getUserId(), actualPrice.subtract(charged));
        } else if (cmp < 0) {
            userService.addBalance(reservation.getUserId(), charged.subtract(actualPrice));
        }
        payment.setAmount(actualPrice);
        paymentRepository.save(payment);
    }

    private Map<String, Object> calculatePriceWithMembership(
            Integer userId, BigDecimal totalHours, BigDecimal hourlyRate) {
        BigDecimal subtotal = totalHours.multiply(hourlyRate).setScale(2, RoundingMode.HALF_UP);
        Membership membership = membershipService.findActiveMembershipOptional(userId);
        if (membership == null) {
            return buildPricingMap(subtotal, BigDecimal.ZERO, null, subtotal);
        }
        BigDecimal discountPercent = membership.getDiscountPercentage();
        BigDecimal totalPrice = MembershipService.applyDiscount(subtotal, discountPercent);
        return buildPricingMap(subtotal, discountPercent, membership.getId(), totalPrice);
    }

    private void refreshActiveSessionPricing(Reservation reservation) {
        LocalDateTime endTime = LocalDateTime.now();
        BigDecimal totalHours = calculateHours(reservation.getStartTime(), endTime);
        BigDecimal hourlyRate = resolveHourlyRate(reservation);
        Map<String, Object> pricing = applyStoredMembershipDiscount(reservation, totalHours, hourlyRate);
        reservation.setEndTime(endTime);
        reservation.setTotalHours(totalHours);
        reservation.setSubtotalPrice((BigDecimal) pricing.get("subtotal"));
        reservation.setTotalPrice((BigDecimal) pricing.get("totalPrice"));
    }

    private void assertMeetsMinimumPurchase(Reservation reservation, Coupon coupon) {
        BigDecimal snacks =
                invoiceService.snackTotalForReservation(reservation.getId());
        BigDecimal qualifying = reservation.getSubtotalPrice().add(snacks).setScale(2, RoundingMode.HALF_UP);
        if (qualifying.compareTo(coupon.getMinimumPurchase()) < 0) {
            throw new ApiException(
                    "Minimum purchase for this coupon is "
                            + coupon.getMinimumPurchase()
                            + " (session + snacks: "
                            + qualifying
                            + ").");
        }
    }

    private BigDecimal applyStoredCouponDiscount(Reservation reservation, BigDecimal afterMembershipTotal) {
        if (reservation.getAppliedCouponId() == null) {
            reservation.setCouponDiscountPercent(BigDecimal.ZERO);
            reservation.setCouponDiscountAmount(BigDecimal.ZERO);
            return afterMembershipTotal;
        }
        Coupon coupon = couponService.findCouponById(reservation.getAppliedCouponId());
        BigDecimal before = afterMembershipTotal;
        BigDecimal after = MembershipService.applyDiscount(before, coupon.getDiscountPercentage());
        reservation.setCouponDiscountPercent(coupon.getDiscountPercentage());
        reservation.setCouponDiscountAmount(before.subtract(after).setScale(2, RoundingMode.HALF_UP));
        return after;
    }

    private Map<String, Object> applyStoredMembershipDiscount(
            Reservation reservation, BigDecimal totalHours, BigDecimal hourlyRate) {
        BigDecimal subtotal = totalHours.multiply(hourlyRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discountPercent = reservation.getMembershipDiscountPercent() != null
                ? reservation.getMembershipDiscountPercent()
                : BigDecimal.ZERO;
        BigDecimal totalPrice = MembershipService.applyDiscount(subtotal, discountPercent);
        return buildPricingMap(subtotal, discountPercent, reservation.getMembershipId(), totalPrice);
    }

    private static Map<String, Object> buildPricingMap(
            BigDecimal subtotal, BigDecimal discountPercent, Integer membershipId, BigDecimal totalPrice) {
        Map<String, Object> pricing = new LinkedHashMap<>();
        pricing.put("subtotal", subtotal);
        pricing.put("discountPercent", discountPercent);
        pricing.put("membershipId", membershipId);
        pricing.put("totalPrice", totalPrice);
        pricing.put("discountAmount", MembershipService.discountAmount(subtotal, discountPercent));
        return pricing;
    }

    private BigDecimal resolveHourlyRate(Reservation reservation) {
        if (reservation.getDeviceId() != null) {
            return deviceService.findDeviceById(reservation.getDeviceId()).getHourlyPrice();
        }
        return roomService.findRoomById(reservation.getRoomId()).getHourlyPrice();
    }

    private void assertNotBooked(
            Integer deviceId, Integer roomId, LocalDateTime start, LocalDateTime end, Integer excludeId) {
        if (deviceId != null) {
            List<Reservation> overlaps =
                    reservationRepository.findOverlappingDeviceReservations(deviceId, start, end, excludeId);
            if (!overlaps.isEmpty()) {
                throw new ApiException("Device is already booked for this time slot.");
            }
        }
        if (roomId != null) {
            List<Reservation> overlaps =
                    reservationRepository.findOverlappingRoomReservations(roomId, start, end, excludeId);
            if (!overlaps.isEmpty()) {
                throw new ApiException("Room is already booked for this time slot.");
            }
        }
    }

    private static void validateBookingTarget(Integer deviceId, Integer roomId) {
        boolean hasDevice = deviceId != null;
        boolean hasRoom = roomId != null;
        if (hasDevice && hasRoom) {
            throw new ApiException(
                    "Book either deviceId (open floor) or roomId (private room — devices are defined by the room's roomType).");
        }
        if (!hasDevice && !hasRoom) {
            throw new ApiException("Provide deviceId for open-floor play or roomId for a private room.");
        }
    }

    private void validateTimeRange(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new ApiException("endTime must be after startTime.");
        }
    }

    private static void validatePaymentMethod(String paymentMethod) {
        if (!PAYMENT_METHODS.contains(paymentMethod)) {
            throw new ApiException("Invalid payment method. Use CASH or BALANCE_CREDIT.");
        }
    }

    private static void assertAvailable(String status, String message) {
        if (status == null || !"AVAILABLE".equalsIgnoreCase(status)) {
            throw new ApiException(message);
        }
    }

    private void markReserved(Integer deviceId, Integer roomId) {
        if (deviceId != null) {
            deviceService.setAvailabilityStatus(deviceId, "RESERVED");
        }
        if (roomId != null) {
            roomService.setAvailabilityStatus(roomId, "RESERVED");
        }
    }

    private void markOccupied(Integer deviceId, Integer roomId) {
        if (deviceId != null) {
            deviceService.setAvailabilityStatus(deviceId, "IN_USE");
        }
        if (roomId != null) {
            roomService.setAvailabilityStatus(roomId, "OCCUPIED");
        }
    }

    private void markAvailable(Integer deviceId, Integer roomId) {
        if (deviceId != null) {
            deviceService.setAvailabilityStatus(deviceId, "AVAILABLE");
        }
        if (roomId != null) {
            roomService.setAvailabilityStatus(roomId, "AVAILABLE");
        }
    }

    private Payment requirePayment(Integer reservationId) {
        Payment payment = paymentRepository.findByReservationId(reservationId);
        if (payment == null) {
            throw new ApiException("Payment not found for reservation.");
        }
        return payment;
    }

    private static Integer requireInteger(Map<String, Object> request, String key) {
        Object value = request.get(key);
        if (value == null) {
            throw new ApiException("Missing required field: " + key);
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            throw new ApiException("Invalid integer for field: " + key);
        }
    }

    private static Integer optionalInteger(Map<String, Object> request, String key) {
        Object value = request.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            throw new ApiException("Invalid integer for field: " + key);
        }
    }

    private static String requireString(Map<String, Object> request, String key) {
        Object value = request.get(key);
        if (value == null || value.toString().isBlank()) {
            throw new ApiException("Missing required field: " + key);
        }
        return value.toString().trim();
    }

    private static LocalDateTime requireDateTime(Map<String, Object> request, String key) {
        Object value = request.get(key);
        if (value == null) {
            throw new ApiException("Missing required field: " + key);
        }
        try {
            return LocalDateTime.parse(value.toString());
        } catch (Exception ex) {
            throw new ApiException("Invalid datetime for field: " + key + ". Use ISO-8601 format.");
        }
    }

    // Before end/coupon: staff auth + what actions are allowed on this reservation.
    public Map<String, Object> getDeskCheck(Integer staffUserId, Integer reservationId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        if (reservationId == null) {
            throw new ApiException("reservationId is required.");
        }
        Reservation reservation = findReservationById(reservationId);
        Payment payment = paymentRepository.findByReservationId(reservationId);
        User customer = userService.findUserById(reservation.getUserId());
        String status = reservation.getReservationStatus();
        boolean active = "ACTIVE".equals(status);
        boolean paid = payment != null && "PAID".equals(payment.getPaymentStatus());
        boolean pendingCash =
                payment != null
                        && "PENDING".equals(payment.getPaymentStatus())
                        && "CASH".equals(payment.getPaymentMethod());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reservationId", reservationId);
        out.put("reservationStatus", status);
        out.put("customerUserId", reservation.getUserId());
        out.put("customerUsername", customer.getUsername());
        out.put("startTime", reservation.getStartTime());
        out.put("endTime", reservation.getEndTime());
        out.put("appliedCouponId", reservation.getAppliedCouponId());
        out.put("hasCouponApplied", reservation.getAppliedCouponId() != null);
        if (payment != null) {
            out.put("paymentStatus", payment.getPaymentStatus());
            out.put("paymentMethod", payment.getPaymentMethod());
            out.put("paymentAmount", payment.getAmount());
        } else {
            out.put("paymentStatus", null);
            out.put("paymentMethod", null);
        }
        out.put("canConfirmCashPayment", active && pendingCash);
        out.put("canApplySessionCoupon", active && reservation.getAppliedCouponId() == null);
        out.put("canEndSession", active && paid);
        out.put("canCancel", active || "PENDING".equals(status));
        return out;
    }
}
