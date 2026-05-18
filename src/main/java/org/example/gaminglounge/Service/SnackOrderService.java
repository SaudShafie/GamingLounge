package org.example.gaminglounge.Service;

import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Reservation;
import org.example.gaminglounge.Model.Snack;
import org.example.gaminglounge.Model.SnackOrder;
import org.example.gaminglounge.Repository.SnackOrderRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SnackOrderService {

    private static final Set<String> SNACK_ORDER_RESERVATION_STATUSES = Set.of("PENDING", "ACTIVE", "FINISHED");

    private final SnackOrderRepository snackOrderRepository;
    private final SnackService snackService;
    private final ReservationService reservationService;
    private final UserService userService;
    private final InvoiceService invoiceService;

    public SnackOrderService(
            SnackOrderRepository snackOrderRepository,
            SnackService snackService,
            ReservationService reservationService,
            UserService userService,
            @Lazy InvoiceService invoiceService) {
        this.snackOrderRepository = snackOrderRepository;
        this.snackService = snackService;
        this.reservationService = reservationService;
        this.userService = userService;
        this.invoiceService = invoiceService;
    }

    public List<SnackOrder> getSnackOrders() {
        List<SnackOrder> snackOrders = snackOrderRepository.findAll();
        if (snackOrders.isEmpty()) {
            throw new ApiException("Snack orders not found");
        }
        return snackOrders;
    }

    public List<SnackOrder> getByReservationId(Integer reservationId) {
        reservationService.findReservationById(reservationId);
        return snackOrderRepository.findByReservationId(reservationId);
    }

    public Map<String, Object> createSnackOrder(Map<String, Object> request) {
        Integer userId = requireInteger(request, "userId");
        Integer snackId = requireInteger(request, "snackId");
        Integer quantity = requireInteger(request, "quantity");
        Integer reservationId = optionalInteger(request, "reservationId");

        userService.findUserById(userId);
        Snack snack = snackService.findSnackById(snackId);
        assertSnackAvailable(snack, quantity);

        Reservation reservation = null;
        if (reservationId != null) {
            reservation = reservationService.findReservationById(reservationId);
            validateReservationForSnackOrder(reservation, userId);
        }

        BigDecimal totalPrice = snack.getPrice()
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);

        SnackOrder order = new SnackOrder();
        order.setUserId(userId);
        order.setSnackId(snackId);
        order.setQuantity(quantity);
        order.setTotalPrice(totalPrice);
        order.setReservationId(reservationId);
        order.setOrderedAt(LocalDateTime.now());
        order = snackOrderRepository.save(order);

        snackService.reduceStock(snackId, quantity);
        userService.deductBalance(userId, totalPrice);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("snackOrder", order);
        result.put("snackName", snack.getSnackName());
        result.put("linkedToReservation", reservationId != null);
        result.put("message", reservationId != null
                ? "Snack order linked to reservation and charged to balance."
                : "Walk-in snack order created and charged to balance.");

        if (reservationId != null) {
            invoiceService.syncInvoiceWithReservation(reservationId);
            result.put("invoiceUpdated", true);
            result.put("invoiceEmailStatus", "PDF will be sent when the session ends.");
        }
        return result;
    }

    public Map<String, Object> createForReservation(Integer reservationId, Map<String, Object> request) {
        request.put("reservationId", reservationId);
        if (!request.containsKey("userId")) {
            Reservation reservation = reservationService.findReservationById(reservationId);
            request.put("userId", reservation.getUserId());
        }
        return createSnackOrder(request);
    }

    public void deleteSnackOrder(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        SnackOrder snackOrder = findSnackOrderById(id);
        snackService.restoreStock(snackOrder.getSnackId(), snackOrder.getQuantity());
        userService.addBalance(snackOrder.getUserId(), snackOrder.getTotalPrice());
        Integer reservationId = snackOrder.getReservationId();
        snackOrderRepository.delete(snackOrder);
        if (reservationId != null) {
            invoiceService.syncInvoiceWithReservation(reservationId);
        }
    }

    public void updateSnackOrder(Integer id, SnackOrder snackOrder) {
        throw new ApiException("Use delete and create a new snack order to change items.");
    }

    public SnackOrder findSnackOrderById(Integer id) {
        SnackOrder snackOrder = snackOrderRepository.findSnackOrderById(id);
        if (snackOrder == null) {
            throw new ApiException("Snack order not found");
        }
        return snackOrder;
    }

    public BigDecimal totalForReservation(Integer reservationId) {
        return snackOrderRepository.findByReservationId(reservationId).stream()
                .map(SnackOrder::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public List<Map<String, String>> buildSnackLineItemsForReservation(Integer reservationId) {
        return snackOrderRepository.findByReservationId(reservationId).stream()
                .map(order -> {
                    Snack snack = snackService.findSnackById(order.getSnackId());
                    Map<String, String> line = new LinkedHashMap<>();
                    line.put(
                            "description",
                            snack.getSnackName() + " × " + order.getQuantity());
                    line.put("total", formatMoney(order.getTotalPrice()));
                    return line;
                })
                .toList();
    }

    private static void validateReservationForSnackOrder(Reservation reservation, Integer userId) {
        if (!reservation.getUserId().equals(userId)) {
            throw new ApiException("Snack order user must match the reservation owner.");
        }
        if (!SNACK_ORDER_RESERVATION_STATUSES.contains(reservation.getReservationStatus())) {
            throw new ApiException("Snacks can only be added to pending, active, or finished reservations.");
        }
    }

    private static void assertSnackAvailable(Snack snack, int quantity) {
        if (!"AVAILABLE".equalsIgnoreCase(snack.getAvailabilityStatus())) {
            throw new ApiException("Snack is out of stock.");
        }
        if (snack.getQuantity() == null || snack.getQuantity() < quantity) {
            throw new ApiException("Not enough snack stock. Available: " + snack.getQuantity());
        }
    }

    static String formatMoney(BigDecimal amount) {
        return "$" + (amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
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
        return requireInteger(request, key);
    }
}
