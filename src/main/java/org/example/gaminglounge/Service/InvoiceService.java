package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Invoice;
import org.example.gaminglounge.Model.Payment;
import org.example.gaminglounge.Model.Reservation;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Model.Snack;
import org.example.gaminglounge.Model.SnackOrder;
import org.example.gaminglounge.Repository.InvoiceRepository;
import org.example.gaminglounge.Repository.PaymentRepository;
import org.example.gaminglounge.Repository.ReservationRepository;
import org.example.gaminglounge.Repository.SnackOrderRepository;
import org.example.gaminglounge.Repository.SnackRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentRepository paymentRepository;
    private final UserService userService;
    private final EmailService emailService;
    private final InvoicePdfService invoicePdfService;
    private final DeviceService deviceService;
    private final RoomService roomService;
    private final SnackOrderRepository snackOrderRepository;
    private final SnackRepository snackRepository;
    @Lazy
    private final CustomerRewardService customerRewardService;

    @Value("${gaminglounge.invoice.tax-rate:0}")
    private BigDecimal taxRate;

    public List<Invoice> getInvoices(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        List<Invoice> invoices = invoiceRepository.findAll();
        if (invoices.isEmpty()) {
            throw new ApiException("Invoices not found");
        }
        return invoices;
    }

    public Invoice findInvoiceById(Integer id) {
        Invoice invoice = invoiceRepository.findInvoiceById(id);
        if (invoice == null) {
            throw new ApiException("Invoice not found");
        }
        return invoice;
    }

    public Invoice findByReservationId(Integer reservationId) {
        Invoice invoice = invoiceRepository.findByReservationId(reservationId);
        if (invoice == null) {
            throw new ApiException("Invoice not found for reservation");
        }
        return invoice;
    }

    // Start invoice when paid; email comes at session end.
    public Map<String, Object> createInvoiceWhenPaymentComplete(Integer reservationId) {
        Reservation reservation = requireReservation(reservationId);
        Payment payment = requirePaidPayment(reservationId);
        Invoice invoice = invoiceRepository.findByReservationId(reservationId);
        if (invoice == null) {
            invoice = new Invoice();
            invoice.setInvoiceNumber(generateInvoiceNumber(reservationId));
            invoice.setIssuedAt(LocalDateTime.now());
            invoice.setReservationId(reservationId);
        }
        applyAmounts(invoice, reservation, payment);
        invoice = invoiceRepository.save(invoice);
        Map<String, Object> result = invoiceResult(invoice, reservation, payment);
        result.put("invoiceEmailStatus", "Pending — PDF will be sent when the session ends.");
        return result;
    }

    // Refresh totals after snacks or price change (no email yet).
    public void syncInvoiceWithReservation(Integer reservationId) {
        Invoice invoice = invoiceRepository.findByReservationId(reservationId);
        if (invoice == null) {
            return;
        }
        if (invoice.getFinalizedAt() != null) {
            return;
        }
        Reservation reservation = requireReservation(reservationId);
        Payment payment = paymentRepository.findByReservationId(reservationId);
        applyAmounts(invoice, reservation, payment);
        invoiceRepository.save(invoice);
    }

    // End of visit: rewards + one invoice PDF email.
    public Map<String, Object> finalizeInvoiceForReservation(Integer reservationId) {
        Reservation reservation = requireReservation(reservationId);
        Payment payment = paymentRepository.findByReservationId(reservationId);
        if (payment == null || !"PAID".equals(payment.getPaymentStatus())) {
            Map<String, Object> skipped = new LinkedHashMap<>();
            skipped.put("invoiceFinalization", "skipped: payment not complete");
            return skipped;
        }

        Invoice invoice = invoiceRepository.findByReservationId(reservationId);
        if (invoice == null) {
            createInvoiceWhenPaymentComplete(reservationId);
            invoice = invoiceRepository.findByReservationId(reservationId);
        }

        if (invoice.getFinalizedAt() != null) {
            Map<String, Object> already = invoiceResult(invoice, reservation, payment);
            already.put("invoiceFinalization", "already finalized");
            already.put("emailNotification", "skipped: invoice already sent");
            return already;
        }

        applyAmounts(invoice, reservation, payment);
        User customer = userService.findUserById(reservation.getUserId());
        Map<String, String> rewardNotifications = customerRewardService.applyRewardsOnInvoice(invoice, customer);
        invoice.setFinalizedAt(LocalDateTime.now());
        invoice = invoiceRepository.save(invoice);

        Map<String, Object> result = invoiceResult(invoice, reservation, payment);
        result.put("rewardNotifications", rewardNotifications);
        result.put("emailNotification", sendInvoiceEmail(customer, invoice, reservation, payment));
        result.put("invoiceFinalization", "complete");
        return result;
    }

    private String sendInvoiceEmail(User user, Invoice invoice, Reservation reservation, Payment payment) {
        if (!StringUtils.hasText(user.getEmail())) {
            return "skipped: user has no email on file";
        }
        try {
            String bookingDescription = resolveBookingLabel(reservation);
            byte[] pdf = invoicePdfService.generateInvoicePdf(
                    invoice, reservation, payment, user, bookingDescription, buildSnackLineItems(reservation.getId()));
            String fileName = invoice.getInvoiceNumber() + ".pdf";
            String subject = "Your GG Gaming Lounge invoice " + invoice.getInvoiceNumber();
            String body = buildInvoiceEmailBody(user, invoice);
            emailService.sendEmailWithPdfAttachment(user.getEmail(), subject, body, pdf, fileName);
            return "Invoice PDF sent to " + user.getEmail();
        } catch (ApiException ex) {
            return "failed: " + ex.getMessage();
        }
    }

    private String resolveBookingLabel(Reservation reservation) {
        if (reservation.getDeviceId() != null) {
            return "Device: " + deviceService.findDeviceById(reservation.getDeviceId()).getDeviceName();
        }
        return "Room: " + roomService.formatBookingLabel(roomService.findRoomById(reservation.getRoomId()));
    }

    static String buildInvoiceEmailBody(User user, Invoice invoice) {
        String name = StringUtils.hasText(user.getUsername()) ? user.getUsername() : "Customer";
        String awardNote = "";
        if (StringUtils.hasText(invoice.getAwardDescription())) {
            awardNote = "\n\nLoyalty award: " + invoice.getAwardDescription();
            if (StringUtils.hasText(invoice.getAwardCouponCode())) {
                awardNote +=
                        "\nSnack voucher code: "
                                + invoice.getAwardCouponCode()
                                + " (redeem on your next visit"
                                + (invoice.getAwardCouponValidUntil() != null
                                        ? ", valid until " + invoice.getAwardCouponValidUntil()
                                        : "")
                                + ").";
            }
            awardNote += "\n";
        }
        return """
                Hello %s,

                Thank you for playing at GG Gaming Lounge!

                Your final invoice is attached as a PDF (%s). It includes your session, snacks, and payment summary.%s
                If you have any questions, contact us at support@gaminglounge.com.

                — GG Gaming Lounge Team
                """
                .formatted(name, invoice.getInvoiceNumber(), awardNote)
                .trim();
    }

    private void applyAmounts(Invoice invoice, Reservation reservation, Payment payment) {
        BigDecimal sessionSubtotal = reservation.getSubtotalPrice() != null
                ? reservation.getSubtotalPrice()
                : reservation.getTotalPrice();
        BigDecimal sessionTotal = reservation.getTotalPrice();
        BigDecimal snackTotal = snackTotalForReservation(reservation.getId());
        BigDecimal combinedBeforeTax = sessionTotal.add(snackTotal).setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = calculateTax(combinedBeforeTax);
        invoice.setSubtotal(sessionSubtotal.add(snackTotal).setScale(2, RoundingMode.HALF_UP));
        invoice.setTax(tax);
        invoice.setTotalAmount(combinedBeforeTax.add(tax).setScale(2, RoundingMode.HALF_UP));
        if (payment != null) {
            payment.setAmount(combinedBeforeTax);
            paymentRepository.save(payment);
        }
    }

    public BigDecimal snackTotalForReservation(Integer reservationId) {
        return snackOrderRepository.findByReservationId(reservationId).stream()
                .map(SnackOrder::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private List<Map<String, String>> buildSnackLineItems(Integer reservationId) {
        return snackOrderRepository.findByReservationId(reservationId).stream()
                .map(order -> {
                    Snack snack = snackRepository.findSnackById(order.getSnackId());
                    Map<String, String> line = new LinkedHashMap<>();
                    String name = snack != null ? snack.getSnackName() : "Snack #" + order.getSnackId();
                    line.put("description", name + " × " + order.getQuantity());
                    line.put("total", SnackOrderService.formatMoney(order.getTotalPrice()));
                    return line;
                })
                .toList();
    }

    private Map<String, Object> invoiceResult(Invoice invoice, Reservation reservation, Payment payment) {
        BigDecimal sessionSubtotal = reservation.getSubtotalPrice() != null
                ? reservation.getSubtotalPrice()
                : reservation.getTotalPrice();
        BigDecimal sessionTotal = reservation.getTotalPrice();
        BigDecimal snackTotal = snackTotalForReservation(reservation.getId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("invoice", invoice);
        result.put("reservationId", reservation.getId());
        result.put("userId", reservation.getUserId());
        result.put("sessionTotal", sessionTotal);
        result.put("snackTotal", snackTotal);
        result.put("grandTotal", sessionTotal.add(snackTotal));
        result.put("membershipDiscountPercent", reservation.getMembershipDiscountPercent());
        result.put("discountAmount", sessionSubtotal.subtract(sessionTotal).max(BigDecimal.ZERO));
        result.put("couponDiscountPercent", reservation.getCouponDiscountPercent());
        result.put("couponDiscountAmount", reservation.getCouponDiscountAmount());
        result.put("paymentMethod", reservation.getPaymentMethod());
        if (payment != null) {
            result.put("paymentStatus", payment.getPaymentStatus());
            result.put("amountPaid", payment.getAmount());
        }
        return result;
    }

    private Payment requirePaidPayment(Integer reservationId) {
        Payment payment = paymentRepository.findByReservationId(reservationId);
        if (payment == null) {
            throw new ApiException("Payment not found for reservation.");
        }
        if (!"PAID".equals(payment.getPaymentStatus())) {
            throw new ApiException("Invoice can only be created after payment is complete (balance charged or cash confirmed).");
        }
        return payment;
    }

    public void deleteInvoice(Integer id) {
        Invoice invoice = invoiceRepository.findInvoiceById(id);
        if (invoice == null) {
            throw new ApiException("Invoice not found");
        }
        invoiceRepository.delete(invoice);
    }

    private Reservation requireReservation(Integer reservationId) {
        Reservation reservation = reservationRepository.findReservationById(reservationId);
        if (reservation == null) {
            throw new ApiException("Reservation not found");
        }
        return reservation;
    }

    private BigDecimal calculateTax(BigDecimal taxableAmount) {
        BigDecimal rate = taxRate != null ? taxRate : BigDecimal.ZERO;
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return taxableAmount.multiply(rate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private static String generateInvoiceNumber(Integer reservationId) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "INV-" + reservationId + "-" + timestamp;
    }
}
