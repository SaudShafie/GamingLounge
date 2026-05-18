package org.example.gaminglounge.Service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Invoice;
import org.example.gaminglounge.Model.Payment;
import org.example.gaminglounge.Model.Reservation;
import org.example.gaminglounge.Model.User;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Builds the invoice PDF from an HTML template.
@Service
@RequiredArgsConstructor
public class InvoicePdfService {

    private static final DateTimeFormatter PDF_TIME =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.ENGLISH);

    private final TemplateEngine templateEngine;
    private final EmployeeService employeeService;

    public byte[] generateInvoicePdf(
            Invoice invoice,
            Reservation reservation,
            Payment payment,
            User user,
            String bookingDescription,
            List<Map<String, String>> snackLines) {
        try {
            String html = templateEngine.process(
                    "invoice", buildContext(invoice, reservation, payment, user, bookingDescription, snackLines));
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html, null);
            builder.toStream(output);
            builder.run();
            return output.toByteArray();
        } catch (IOException e) {
            throw new ApiException("Failed to generate invoice PDF: " + e.getMessage());
        }
    }

    private Context buildContext(
            Invoice invoice,
            Reservation reservation,
            Payment payment,
            User user,
            String bookingDescription,
            List<Map<String, String>> snackLines) {
        BigDecimal sessionSubtotal = reservation.getSubtotalPrice() != null
                ? reservation.getSubtotalPrice()
                : reservation.getTotalPrice();
        BigDecimal sessionTotal = reservation.getTotalPrice();
        List<Map<String, String>> lines = snackLines != null ? snackLines : List.of();
        BigDecimal snackTotal = invoice.getSubtotal().subtract(sessionSubtotal).max(BigDecimal.ZERO);
        BigDecimal membershipPercent =
                reservation.getMembershipDiscountPercent() != null
                        ? reservation.getMembershipDiscountPercent()
                        : BigDecimal.ZERO;
        BigDecimal afterMembership = MembershipService.applyDiscount(sessionSubtotal, membershipPercent);
        BigDecimal membershipDiscount = sessionSubtotal.subtract(afterMembership).max(BigDecimal.ZERO);
        boolean hasMembershipDiscount = membershipDiscount.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal couponDiscount =
                reservation.getCouponDiscountAmount() != null
                        ? reservation.getCouponDiscountAmount()
                        : BigDecimal.ZERO;
        boolean hasCouponDiscount = couponDiscount.compareTo(BigDecimal.ZERO) > 0;
        boolean hasSnacks = !lines.isEmpty();

        Context context = new Context();
        context.setVariable("invoice", invoice);
        context.setVariable("customerName", user.getUsername());
        context.setVariable("customerEmail", user.getEmail());
        context.setVariable("issuedAtFormatted", invoice.getIssuedAt().format(PDF_TIME));
        context.setVariable("bookingDescription", bookingDescription);
        context.setVariable("sessionStartFormatted", reservation.getStartTime().format(PDF_TIME));
        context.setVariable("sessionEndFormatted", reservation.getEndTime().format(PDF_TIME));
        context.setVariable("totalHours", reservation.getTotalHours());
        context.setVariable("paymentMethodLabel", formatPaymentMethod(reservation.getPaymentMethod()));
        context.setVariable("paymentStatusLabel", formatPaymentStatus(payment));
        context.setVariable("lineItemDescription", "Gaming session — " + bookingDescription);
        context.setVariable("subtotalFormatted", formatMoney(sessionSubtotal));
        context.setVariable("hasMembershipDiscount", hasMembershipDiscount);
        context.setVariable("membershipDiscountPercent", reservation.getMembershipDiscountPercent());
        context.setVariable("membershipDiscountFormatted", "-" + formatMoney(membershipDiscount));
        context.setVariable("hasCouponDiscount", hasCouponDiscount);
        context.setVariable("couponDiscountPercent", reservation.getCouponDiscountPercent());
        context.setVariable("couponDiscountFormatted", "-" + formatMoney(couponDiscount));
        context.setVariable("sessionTotalFormatted", formatMoney(sessionTotal));
        context.setVariable("hasSnacks", hasSnacks);
        context.setVariable("snackLines", lines);
        context.setVariable("snacksTotalFormatted", formatMoney(snackTotal));
        boolean hasAward = StringUtils.hasText(invoice.getAwardDescription());
        context.setVariable("hasAward", hasAward);
        context.setVariable("awardDescription", invoice.getAwardDescription());
        context.setVariable(
                "awardValueFormatted",
                formatMoney(invoice.getAwardValue() != null ? invoice.getAwardValue() : BigDecimal.ZERO));
        boolean hasAwardCoupon = StringUtils.hasText(invoice.getAwardCouponCode());
        context.setVariable("hasAwardCoupon", hasAwardCoupon);
        context.setVariable("awardCouponCode", invoice.getAwardCouponCode());
        context.setVariable(
                "awardCouponValidUntil",
                invoice.getAwardCouponValidUntil() != null ? invoice.getAwardCouponValidUntil().toString() : "");
        context.setVariable("taxFormatted", formatMoney(invoice.getTax()));
        context.setVariable("totalAmountFormatted", formatMoney(invoice.getTotalAmount()));
        String servedBy = employeeService.formatEmployeeName(reservation.getEndedByEmployeeId());
        context.setVariable("hasServedBy", StringUtils.hasText(servedBy));
        context.setVariable("servedByName", servedBy);
        return context;
    }

    private static String formatMoney(BigDecimal amount) {
        if (amount == null) {
            return "$0.00";
        }
        return "$" + amount.setScale(2, RoundingMode.HALF_UP);
    }

    private static String formatPaymentMethod(String method) {
        if (method == null) {
            return "N/A";
        }
        return switch (method) {
            case "BALANCE_CREDIT" -> "Balance credit";
            case "CASH" -> "Cash";
            default -> method;
        };
    }

    private static String formatPaymentStatus(Payment payment) {
        if (payment == null || payment.getPaymentStatus() == null) {
            return "N/A";
        }
        return switch (payment.getPaymentStatus()) {
            case "PAID" -> "Paid";
            case "PENDING" -> "Pending";
            case "FAILED" -> "Failed";
            default -> payment.getPaymentStatus();
        };
    }
}
