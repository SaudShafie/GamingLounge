package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Coupon;
import org.example.gaminglounge.Model.Employee;
import org.example.gaminglounge.Model.Membership;
import org.example.gaminglounge.Model.Payment;
import org.example.gaminglounge.Model.Reservation;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Repository.CouponRepository;
import org.example.gaminglounge.Repository.EmployeeRepository;
import org.example.gaminglounge.Repository.MembershipRepository;
import org.example.gaminglounge.Repository.ReservationRepository;
import org.example.gaminglounge.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final DateTimeFormatter RESERVATION_TIME_FORMAT =
            DateTimeFormatter.ofPattern("EEE, MMM d yyyy 'at' h:mm a", Locale.ENGLISH);

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final ReservationRepository reservationRepository;
    private final MembershipRepository membershipRepository;
    private final CouponRepository couponRepository;
    private final WhatsAppService whatsAppService;
    private final EmailService emailService;
    private final TemplateEngine templateEngine;

    @Value("${gaminglounge.reservation.arrival-minutes-before:15}")
    private int arrivalMinutesBefore;

    @Value("${gaminglounge.loyalty.points-per-visit:10}")
    private int loyaltyPointsPerVisit;

    @Value("${gaminglounge.loyalty.points-for-free-snack-reward:30}")
    private int loyaltyPointsForFreeSnackReward;

    public List<User> getUsers(Integer staffUserId) {
        requireEmployeeOrAdmin(staffUserId);
        List<User> users = userRepository.findAll();
        if (users.isEmpty()) {
            throw new ApiException("Users not found");
        }
        return users;
    }

    public void addUser(User user) {
        if (user.getBalance() == null) {
            user.setBalance(BigDecimal.ZERO);
        }
        user.setLoyaltyPoints(0);
        userRepository.save(user);
    }

    public void deleteUser(Integer id, Integer staffUserId) {
        requireEmployeeOrAdmin(staffUserId);
        User user = userRepository.findUserById(id);
        if (user == null) {
            throw new ApiException("User not found");
        }
        userRepository.delete(user);
    }

    public void updateUser(Integer id, Integer staffUserId, User user) {
        requireEmployeeOrAdmin(staffUserId);
        User existing = userRepository.findUserById(id);
        if (existing == null) {
            throw new ApiException("User not found");
        }
        existing.setUsername(user.getUsername());
        existing.setEmail(user.getEmail());
        existing.setPhoneNumber(user.getPhoneNumber());
        existing.setPassword(user.getPassword());
        existing.setTotalSpent(user.getTotalSpent());
        existing.setBalance(user.getBalance());
        existing.setRole(user.getRole());
        userRepository.save(existing);
    }

    public BigDecimal getBalance(Integer id) {
        User user = findUserById(id);
        return user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
    }

    public void deductBalance(Integer userId, BigDecimal amount) {
        User user = findUserById(userId);
        BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
        if (balance.compareTo(amount) < 0) {
            throw new ApiException("Insufficient balance. Required: " + amount + ", available: " + balance);
        }
        user.setBalance(balance.subtract(amount));
        userRepository.save(user);
    }

    public void addBalance(Integer userId, BigDecimal amount) {
        User user = findUserById(userId);
        BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
        user.setBalance(balance.add(amount));
        userRepository.save(user);
    }

    public void addToTotalSpent(Integer userId, BigDecimal amount) {
        User user = findUserById(userId);
        BigDecimal spent = user.getTotalSpent() != null ? user.getTotalSpent() : BigDecimal.ZERO;
        user.setTotalSpent(spent.add(amount));
        userRepository.save(user);
    }

    public User findUserById(Integer id) {
        User user = userRepository.findUserById(id);
        if (user == null) {
            throw new ApiException("User not found");
        }
        return user;
    }

    public void requireEmployeeOrAdmin(Integer userId) {
        if (userId == null) {
            throw new ApiException("staffUserId is required (employee or admin user id).");
        }
        User user = findUserById(userId);
        String role = user.getRole();
        if (!"EMPLOYEE".equals(role) && !"ADMIN".equals(role)) {
            throw new ApiException("Only employees or admins can perform this action.");
        }
        if ("ADMIN".equals(role)) {
            return;
        }
        Employee employee = employeeRepository.findByUserId(userId);
        if (employee == null) {
            throw new ApiException(
                    "This account has no employee profile. Ask an admin to hire you via POST /employee/add-employee.");
        }
        if (!"ACTIVE".equals(employee.getStatus())) {
            throw new ApiException("Employee profile is not active.");
        }
    }

    // Login account when hiring staff.
    public User createStaffUser(String username, String password, Employee employee) {
        if (userRepository.findUserByUsername(username) != null) {
            throw new ApiException("Username already taken.");
        }
        if (userRepository.findUserByEmail(employee.getEmail()) != null) {
            throw new ApiException("Email already registered as a user.");
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(employee.getEmail());
        user.setPhoneNumber(employee.getPhoneNumber());
        user.setPassword(password);
        user.setRole(employee.getRole());
        user.setTotalSpent(BigDecimal.ZERO);
        user.setBalance(BigDecimal.ZERO);
        user.setLoyaltyPoints(0);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public void syncStaffContactFromEmployee(Employee employee) {
        User user = findUserById(employee.getUserId());
        user.setEmail(employee.getEmail());
        user.setPhoneNumber(employee.getPhoneNumber());
        user.setRole(employee.getRole());
        userRepository.save(user);
    }

    public User findUserByUsername(String username) {
        User user = userRepository.findUserByUsername(username);
        if (user == null) {
            throw new ApiException("User not found");
        }
        return user;
    }

    public User findUserByEmail(String email) {
        User user = userRepository.findUserByEmail(email);
        if (user == null) {
            throw new ApiException("User not found");
        }
        return user;
    }
    // Add hidden points after each visit.
    public void addLoyaltyPointsForVisit(Integer userId) {
        if (loyaltyPointsPerVisit <= 0) {
            return;
        }
        User user = findUserById(userId);
        int current = user.getLoyaltyPoints() != null ? user.getLoyaltyPoints() : 0;
        user.setLoyaltyPoints(current + loyaltyPointsPerVisit);
        userRepository.save(user);
    }

    // Take points off when they get a free snack reward.
    public void deductLoyaltyPointsForFreeSnackReward(Integer userId) {
        if (loyaltyPointsForFreeSnackReward <= 0) {
            return;
        }
        User user = findUserById(userId);
        int current = user.getLoyaltyPoints() != null ? user.getLoyaltyPoints() : 0;
        int deduct = Math.min(current, loyaltyPointsForFreeSnackReward);
        user.setLoyaltyPoints(current - deduct);
        userRepository.save(user);
    }

    public int getInternalLoyaltyPoints(Integer userId) {
        User user = findUserById(userId);
        return user.getLoyaltyPoints() != null ? user.getLoyaltyPoints() : 0;
    }

    public String sendReservationConfirmationWhatsApp(
            User user, Reservation reservation, Payment payment, String bookingLabel) {
        if (!StringUtils.hasText(user.getPhoneNumber())) {
            throw new ApiException("User has no phone number for WhatsApp notifications.");
        }
        LocalDateTime arriveBy = reservation.getStartTime().minusMinutes(arrivalMinutesBefore);
        String message = buildReservationWhatsAppMessage(
                user.getUsername(), reservation, payment, bookingLabel, arriveBy, arrivalMinutesBefore);
        whatsAppService.sendWhatsAppMessage(user.getPhoneNumber(), message);
        return "Reservation details sent via WhatsApp.";
    }

    public String sendReservationConfirmationEmail(
            User user, Reservation reservation, Payment payment, String bookingLabel) {
        if (!StringUtils.hasText(user.getEmail())) {
            return "skipped: user has no email on file";
        }
        LocalDateTime arriveBy = reservation.getStartTime().minusMinutes(arrivalMinutesBefore);
        String plainBody = buildReservationEmailBody(
                user.getUsername(), reservation, payment, bookingLabel, arriveBy, arrivalMinutesBefore);
        String htmlBody = renderReservationConfirmationHtml(
                user.getUsername(), reservation, payment, bookingLabel, arriveBy, arrivalMinutesBefore);
        String subject = "Your GG Gaming Lounge reservation #" + reservation.getId() + " is confirmed";
        emailService.sendHtmlEmail(user.getEmail(), subject, htmlBody, plainBody);
        return "Reservation confirmation sent to " + user.getEmail();
    }

    static String buildReservationWhatsAppMessage(
            String username,
            Reservation reservation,
            Payment payment,
            String bookingLabel,
            LocalDateTime arriveBy,
            int arrivalMinutesBefore) {
        String name = StringUtils.hasText(username) ? username.trim() : "there";
        String paymentLine = buildReservationPaymentLine(payment);
        String sessionWindow = formatReservationTime(reservation.getStartTime())
                + " – "
                + formatReservationTime(reservation.getEndTime());

        return """
                Hello %s! 🎮

                Your Gaming Lounge reservation is confirmed.

                *Booking:* %s
                *Reservation #%s*
                *Session:* %s
                *Total hours:* %s
                *Total:* %s
                %s

                *Please arrive by:* %s
                (We recommend arriving at least %d minutes before your session starts.)

                *House rules:*
                • Pay at the front desk before play if your booking is cash and still pending.
                • Arrive on time — late arrival does not extend your session.
                • Treat equipment and other guests with respect.
                • No outside food or drinks near gaming stations unless staff allows it.
                • Tell staff when you are ready to end your session.

                Questions? Reply here or call the lounge.
                — Gaming Lounge Team"""
                .formatted(
                        name,
                        bookingLabel,
                        reservation.getId(),
                        sessionWindow,
                        reservation.getTotalHours(),
                        reservation.getTotalPrice(),
                        paymentLine,
                        formatReservationTime(arriveBy),
                        arrivalMinutesBefore)
                .trim();
    }

    private String renderReservationConfirmationHtml(
            String username,
            Reservation reservation,
            Payment payment,
            String bookingLabel,
            LocalDateTime arriveBy,
            int arrivalMinutesBefore) {
        String name = StringUtils.hasText(username) ? username.trim() : "there";
        String sessionWindow = formatReservationTime(reservation.getStartTime())
                + " – "
                + formatReservationTime(reservation.getEndTime());
        BigDecimal total = reservation.getTotalPrice() != null ? reservation.getTotalPrice() : BigDecimal.ZERO;

        Context context = new Context();
        context.setVariable("customerName", name);
        context.setVariable("reservationId", reservation.getId());
        context.setVariable("bookingLabel", bookingLabel);
        context.setVariable("sessionWindow", sessionWindow);
        context.setVariable("totalHours", reservation.getTotalHours());
        context.setVariable("totalPriceFormatted", formatMoney(total));
        context.setVariable("arriveByFormatted", formatReservationTime(arriveBy));
        context.setVariable("arrivalMinutesBefore", arrivalMinutesBefore);
        boolean paid = payment != null && "PAID".equals(payment.getPaymentStatus());
        boolean cashPending =
                payment != null
                        && "CASH".equals(payment.getPaymentMethod())
                        && !paid;
        context.setVariable("paymentPaid", paid);
        context.setVariable(
                "paymentBalanceCredit",
                paid && payment != null && "BALANCE_CREDIT".equals(payment.getPaymentMethod()));
        context.setVariable("paymentCashPending", cashPending);
        context.setVariable("paymentPending", !paid && !cashPending);
        return templateEngine.process("reservation-confirmation", context);
    }

    private static String formatMoney(BigDecimal amount) {
        return "$" + amount.setScale(2, RoundingMode.HALF_UP);
    }

    static String buildReservationEmailBody(
            String username,
            Reservation reservation,
            Payment payment,
            String bookingLabel,
            LocalDateTime arriveBy,
            int arrivalMinutesBefore) {
        String name = StringUtils.hasText(username) ? username.trim() : "there";
        String paymentLine = buildReservationPaymentLinePlain(payment);
        String sessionWindow = formatReservationTime(reservation.getStartTime())
                + " – "
                + formatReservationTime(reservation.getEndTime());

        return """
                Hello %s,

                Your Gaming Lounge reservation is confirmed.

                Booking: %s
                Reservation #%s
                Session: %s
                Total hours: %s
                Total: %s
                %s

                Please arrive by: %s
                (We recommend arriving at least %d minutes before your session starts.)

                Your final invoice PDF will be emailed when your session ends.

                House rules:
                - Pay at the front desk before play if your booking is cash and still pending.
                - Arrive on time — late arrival does not extend your session.
                - Treat equipment and other guests with respect.

                Questions? Contact the lounge.
                — Gaming Lounge Team
                """
                .formatted(
                        name,
                        bookingLabel,
                        reservation.getId(),
                        sessionWindow,
                        reservation.getTotalHours(),
                        reservation.getTotalPrice(),
                        paymentLine,
                        formatReservationTime(arriveBy),
                        arrivalMinutesBefore)
                .trim();
    }

    private static String buildReservationPaymentLinePlain(Payment payment) {
        if (payment == null) {
            return "Payment: status unknown";
        }
        if ("PAID".equals(payment.getPaymentStatus())) {
            if ("BALANCE_CREDIT".equals(payment.getPaymentMethod())) {
                return "Payment: Paid (balance credit)";
            }
            return "Payment: Paid";
        }
        if ("CASH".equals(payment.getPaymentMethod())) {
            return "Payment: Waiting for cash — pay at the front desk before your session starts.";
        }
        return "Payment: Pending";
    }

    private static String buildReservationPaymentLine(Payment payment) {
        if (payment == null) {
            return "*Payment:* Status unknown";
        }
        if ("PAID".equals(payment.getPaymentStatus())) {
            if ("BALANCE_CREDIT".equals(payment.getPaymentMethod())) {
                return "*Payment:* ✅ Paid (balance credit)";
            }
            return "*Payment:* ✅ Paid";
        }
        if ("CASH".equals(payment.getPaymentMethod())) {
            return "*Payment:* ⏳ Waiting for cash — pay at the front desk before your session starts.";
        }
        return "*Payment:* ⏳ Pending";
    }

    private static String formatReservationTime(LocalDateTime time) {
        return time.format(RESERVATION_TIME_FORMAT);
    }

    // Front desk: one call for customer balance, loyalty, session, membership, coupons.
    public Map<String, Object> getCustomerDeskLookup(Integer staffUserId, Integer customerUserId) {
        requireEmployeeOrAdmin(staffUserId);
        if (customerUserId == null) {
            throw new ApiException("customerUserId is required.");
        }
        User customer = findUserById(customerUserId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("userId", customer.getId());
        out.put("username", customer.getUsername());
        out.put("email", customer.getEmail());
        out.put("phoneNumber", customer.getPhoneNumber());
        out.put("balance", getBalance(customerUserId));
        out.put("loyaltyPoints", getInternalLoyaltyPoints(customerUserId));
        out.put(
                "finishedVisits",
                reservationRepository.countByUserIdAndReservationStatus(customerUserId, "FINISHED"));
        List<Reservation> active =
                reservationRepository.findByUserIdAndReservationStatus(customerUserId, "ACTIVE");
        out.put("activeReservationCount", active.size());
        out.put("activeReservations", active);
        List<Membership> memberships =
                membershipRepository.findActiveByUserId(customerUserId, LocalDate.now());
        out.put("activeMembershipCount", memberships.size());
        out.put("activeMemberships", memberships);
        out.put("usableCoupons", summarizeUsableCoupons(customerUserId));
        return out;
    }

    private List<Map<String, Object>> summarizeUsableCoupons(Integer customerUserId) {
        LocalDate today = LocalDate.now();
        return couponRepository.findAll().stream()
                .filter(c -> customerUserId.equals(c.getUserId()))
                .filter(c -> "ISSUED".equals(c.getStatus()) || "ACTIVE".equals(c.getStatus()))
                .filter(c -> c.getExpirationDate() != null && !c.getExpirationDate().isBefore(today))
                .map(UserService::couponSummary)
                .toList();
    }

    private static Map<String, Object> couponSummary(Coupon coupon) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("couponCode", coupon.getCouponCode());
        row.put("status", coupon.getStatus());
        row.put("discountPercentage", coupon.getDiscountPercentage());
        row.put("expirationDate", coupon.getExpirationDate().toString());
        row.put(
                "snackVoucher",
                coupon.getCouponCode() != null && coupon.getCouponCode().contains("-SNACK-"));
        return row;
    }

}
