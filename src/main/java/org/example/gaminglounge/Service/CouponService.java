package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Coupon;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Repository.CouponRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CouponService {

    private static final DateTimeFormatter COUPON_DATE =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

    private final CouponRepository couponRepository;
    private final EmailService emailService;
    private final UserService userService;
    private final TemplateEngine templateEngine;

    @Value("${gaminglounge.reward.coupon-valid-days:90}")
    private int couponValidDays;

    public List<Coupon> getCoupons(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        List<Coupon> coupons = couponRepository.findAll();
        if (coupons.isEmpty()) {
            throw new ApiException("Coupons not found");
        }
        return coupons;
    }

    // Staff makes a coupon, emails it; desk redeem turns it ACTIVE.
    public Map<String, Object> createCouponForUser(Integer staffUserId, Coupon coupon, String message) {
        userService.requireEmployeeOrAdmin(staffUserId);
        if (coupon.getUserId() == null) {
            throw new ApiException("userId is required — assign the coupon to a customer.");
        }
        User user = userService.findUserById(coupon.getUserId());
        if (coupon.getDiscountPercentage() == null) {
            throw new ApiException("discountPercentage is required.");
        }
        String code = normalizeCode(coupon.getCouponCode());
        if (!StringUtils.hasText(code)) {
            code = "GG-" + user.getId() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        }
        if (couponRepository.findByCouponCode(code) != null) {
            throw new ApiException("Coupon code already exists: " + code);
        }
        if (coupon.getExpirationDate() == null) {
            coupon.setExpirationDate(LocalDate.now().plusDays(couponValidDays));
        }
        if (coupon.getMinimumPurchase() == null) {
            coupon.setMinimumPurchase(BigDecimal.ZERO);
        }
        coupon.setCouponCode(code);
        coupon.setStatus("ISSUED");
        coupon = couponRepository.save(coupon);

        String emailMessage =
                StringUtils.hasText(message)
                        ? message
                        : "Show this code at the front desk during your next visit. Staff will apply it to your active session before checkout.";
        String emailStatus =
                emailCoupon(user, coupon, emailMessage, false, "Your lounge coupon");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("coupon", coupon);
        result.put("emailNotification", emailStatus);
        result.put(
                "message",
                "Coupon created and emailed. Apply during an active session before end: PUT .../redeem/{code}/reservation/{id}.");
        return result;
    }

    public Coupon validateForSessionApply(String couponCode, Integer userId) {
        Coupon coupon = requireCouponByCode(couponCode);
        assertNotExpired(coupon);
        assertSessionDiscountCoupon(coupon);

        if ("USED".equals(coupon.getStatus())) {
            throw new ApiException("Coupon was already used.");
        }
        if (!"ISSUED".equals(coupon.getStatus()) && !"ACTIVE".equals(coupon.getStatus())) {
            throw new ApiException("Coupon cannot be applied in status: " + coupon.getStatus());
        }
        if (coupon.getUserId() != null && !coupon.getUserId().equals(userId)) {
            throw new ApiException("This coupon belongs to another customer.");
        }
        return coupon;
    }

    public void markUsedOnReservation(Coupon coupon, Integer reservationId) {
        coupon.setStatus("USED");
        coupon.setAppliedReservationId(reservationId);
        couponRepository.save(coupon);
    }

    // Free snack voucher from loyalty — redeem at snack counter (not on session billing).
    public Map<String, Object> redeemSnackVoucher(Integer staffUserId, String couponCode) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Coupon coupon = requireCouponByCode(couponCode);
        assertNotExpired(coupon);
        if (coupon.getCouponCode() == null || !coupon.getCouponCode().contains("-SNACK-")) {
            throw new ApiException(
                    "This is a session discount coupon. Apply it during an active reservation before the session ends.");
        }
        if ("USED".equals(coupon.getStatus())) {
            throw new ApiException("Snack voucher was already redeemed.");
        }
        coupon.setStatus("USED");
        couponRepository.save(coupon);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("coupon", coupon);
        result.put("message", "Snack voucher redeemed. Customer can claim their free snack.");
        return result;
    }

    public Coupon lookupByCode(String couponCode) {
        Coupon coupon = requireCouponByCode(couponCode);
        assertNotExpired(coupon);
        return coupon;
    }

    public void deleteCoupon(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Coupon coupon = requireCoupon(id);
        couponRepository.delete(coupon);
    }

    public void updateCoupon(Integer id, Integer staffUserId, Coupon coupon) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Coupon existing = requireCoupon(id);
        existing.setCouponCode(coupon.getCouponCode());
        existing.setDiscountPercentage(coupon.getDiscountPercentage());
        existing.setExpirationDate(coupon.getExpirationDate());
        existing.setMinimumPurchase(coupon.getMinimumPurchase());
        existing.setStatus(coupon.getStatus());
        existing.setUserId(coupon.getUserId());
        couponRepository.save(existing);
    }

    public Coupon findCouponById(Integer id) {
        return requireCoupon(id);
    }

    // Small discount email for regulars (new code each time).
    public String emailRegularCoupon(User user, BigDecimal discountPercent, String message) {
        String code = "GG-" + user.getId() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return emailCoupon(
                user,
                saveRewardCoupon(user.getId(), code, discountPercent, BigDecimal.TEN),
                message,
                false,
                "Thanks for playing!");
    }

    // Free snack code goes on the invoice PDF.
    public Coupon issueFreeSnackVoucher(Integer userId, String snackName) {
        if (!StringUtils.hasText(snackName)) {
            snackName = "snack of your choice";
        }
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String code = "GG-" + userId + "-SNACK-" + suffix;
        Coupon coupon = new Coupon();
        coupon.setCouponCode(code);
        coupon.setDiscountPercentage(new BigDecimal("100"));
        coupon.setExpirationDate(LocalDate.now().plusDays(couponValidDays));
        coupon.setMinimumPurchase(BigDecimal.ZERO);
        coupon.setStatus("ACTIVE");
        coupon.setUserId(userId);
        return couponRepository.save(coupon);
    }

    // Milestone coupon on every 3rd finished visit — ACTIVE, valid for the next session.
    public String emailVisitMilestoneCoupon(User user, int visitCount, BigDecimal discountPercent) {
        String code = "GG-" + user.getId() + "-V" + visitCount;
        Coupon coupon = couponRepository.findByCouponCode(code);
        if (coupon == null) {
            coupon = saveRewardCoupon(user.getId(), code, discountPercent, BigDecimal.valueOf(15));
        } else {
            coupon = reactivateRewardCoupon(coupon, discountPercent, BigDecimal.valueOf(15));
        }
        return emailCoupon(
                user,
                coupon,
                "Congratulations on your "
                        + visitCount
                        + "th visit! Book your next session and ask staff to apply this code before you end your visit.",
                true,
                "Visit milestone unlocked!");
    }

    private Coupon saveRewardCoupon(
            Integer userId, String code, BigDecimal discountPercent, BigDecimal minPurchase) {
        Coupon coupon = new Coupon();
        coupon.setCouponCode(code);
        coupon.setDiscountPercentage(discountPercent);
        coupon.setExpirationDate(LocalDate.now().plusDays(couponValidDays));
        coupon.setMinimumPurchase(minPurchase);
        coupon.setStatus("ACTIVE");
        coupon.setUserId(userId);
        coupon.setAppliedReservationId(null);
        return couponRepository.save(coupon);
    }

    private Coupon reactivateRewardCoupon(
            Coupon coupon, BigDecimal discountPercent, BigDecimal minPurchase) {
        if ("USED".equals(coupon.getStatus()) || "EXPIRED".equals(coupon.getStatus())) {
            coupon.setStatus("ACTIVE");
            coupon.setAppliedReservationId(null);
        }
        coupon.setDiscountPercentage(discountPercent);
        coupon.setMinimumPurchase(minPurchase);
        coupon.setExpirationDate(LocalDate.now().plusDays(couponValidDays));
        return couponRepository.save(coupon);
    }

    private String emailCoupon(
            User user, Coupon coupon, String message, boolean milestone, String emailTitle) {
        if (!StringUtils.hasText(user.getEmail())) {
            return "skipped: user has no email on file";
        }
        try {
            String name = StringUtils.hasText(user.getUsername()) ? user.getUsername() : "Customer";
            String plainBody = buildCouponPlainBody(name, message, coupon);
            String htmlBody = renderCouponHtml(name, message, coupon, milestone, emailTitle);
            String subject = "Your GG Gaming Lounge coupon — " + coupon.getCouponCode();
            emailService.sendHtmlEmail(user.getEmail(), subject, htmlBody, plainBody);
            return "Coupon email sent to " + user.getEmail();
        } catch (ApiException ex) {
            return "failed: " + ex.getMessage();
        }
    }

    private String renderCouponHtml(
            String customerName, String message, Coupon coupon, boolean milestone, String emailTitle) {
        Context context = new Context();
        context.setVariable("customerName", customerName);
        context.setVariable("message", message);
        context.setVariable("emailTitle", emailTitle);
        context.setVariable("couponCode", coupon.getCouponCode());
        context.setVariable("discountBadge", formatPercent(coupon.getDiscountPercentage()) + " OFF");
        context.setVariable("minimumPurchaseFormatted", formatMoney(coupon.getMinimumPurchase()));
        context.setVariable(
                "expirationDate",
                coupon.getExpirationDate() != null
                        ? coupon.getExpirationDate().format(COUPON_DATE)
                        : "—");
        context.setVariable("milestone", milestone);
        context.setVariable("needsDeskActivation", "ISSUED".equals(coupon.getStatus()));
        return templateEngine.process("coupon-email", context);
    }

    private static String buildCouponPlainBody(String name, String message, Coupon coupon) {
        return """
                Hello %s,

                %s

                Code: %s
                %s%% off your next session (min. %s), valid until %s.

                — GG Gaming Lounge
                """
                .formatted(
                        name,
                        message,
                        coupon.getCouponCode(),
                        coupon.getDiscountPercentage().stripTrailingZeros().toPlainString(),
                        formatMoney(coupon.getMinimumPurchase()),
                        coupon.getExpirationDate() != null
                                ? coupon.getExpirationDate().format(COUPON_DATE)
                                : "—")
                .trim();
    }

    private static String formatPercent(BigDecimal percent) {
        return percent.setScale(0, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    private static String formatMoney(BigDecimal amount) {
        return "$" + amount.setScale(2, RoundingMode.HALF_UP);
    }

    private Coupon requireCoupon(Integer id) {
        Coupon coupon = couponRepository.findCouponById(id);
        if (coupon == null) {
            throw new ApiException("Coupon not found");
        }
        return coupon;
    }

    private Coupon requireCouponByCode(String couponCode) {
        if (!StringUtils.hasText(couponCode)) {
            throw new ApiException("couponCode is required.");
        }
        Coupon coupon = couponRepository.findByCouponCode(normalizeCode(couponCode));
        if (coupon == null) {
            throw new ApiException("Coupon not found for code: " + couponCode);
        }
        return coupon;
    }

    private static void assertSessionDiscountCoupon(Coupon coupon) {
        if (coupon.getCouponCode() != null && coupon.getCouponCode().contains("-SNACK-")) {
            throw new ApiException(
                    "Snack vouchers are for a free snack on a future visit, not session billing. Redeem at the snack counter.");
        }
    }

    private void assertNotExpired(Coupon coupon) {
        if (coupon.getExpirationDate() != null && coupon.getExpirationDate().isBefore(LocalDate.now())) {
            if (!"EXPIRED".equals(coupon.getStatus())) {
                coupon.setStatus("EXPIRED");
                couponRepository.save(coupon);
            }
            throw new ApiException("Coupon expired on " + coupon.getExpirationDate());
        }
    }

    private static String normalizeCode(String code) {
        return code != null ? code.trim().toUpperCase() : null;
    }
}
