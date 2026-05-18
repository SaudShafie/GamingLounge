package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Coupon;
import org.example.gaminglounge.Model.Invoice;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Repository.ReservationRepository;
import org.example.gaminglounge.Model.AIRecommendation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

// Rewards run once when the session ends and the invoice is finalized.
@Service
@RequiredArgsConstructor
public class CustomerRewardService {

    private final AIRecommendationService aiRecommendationService;
    private final CouponService couponService;
    private final WhatsAppService whatsAppService;
    private final ReservationRepository reservationRepository;
    private final UserService userService;

    @Value("${gaminglounge.reward.regular-min-visits:2}")
    private int regularMinVisits;

    @Value("${gaminglounge.reward.visit-coupon-interval:3}")
    private int visitCouponInterval;

    @Value("${gaminglounge.reward.milestone-discount-percent:10}")
    private BigDecimal milestoneDiscountPercent;

    @Value("${gaminglounge.reward.regular-discount-percent:5}")
    private BigDecimal regularDiscountPercent;

    @Value("${gaminglounge.loyalty.min-points-for-ai-reward:30}")
    private int minPointsForAiReward;

    // Visit end: optional milestone email, then free snack on invoice if loyalty threshold met.
    public Map<String, String> applyRewardsOnInvoice(Invoice invoice, User user) {
        Map<String, String> out = new LinkedHashMap<>();
        long completedVisits = finishedVisits(user.getId());
        int loyaltyPoints = userService.getInternalLoyaltyPoints(user.getId());
        boolean milestoneVisit = completedVisits > 0 && completedVisits % visitCouponInterval == 0;

        invoice.setAwardDescription(null);
        invoice.setAwardValue(null);
        invoice.setAwardCouponCode(null);
        invoice.setAwardCouponValidUntil(null);
        out.put("completedVisits", String.valueOf(completedVisits));
        out.put("loyaltyPoints", String.valueOf(loyaltyPoints));

        if (milestoneVisit) {
            out.put(
                    "couponEmail",
                    couponService.emailVisitMilestoneCoupon(
                            user, (int) completedVisits, milestoneDiscountPercent));
            out.put("rewardType", "MILESTONE_COUPON");
        }

        if (loyaltyPoints >= minPointsForAiReward) {
            return applyFreeSnackReward(invoice, user, out, milestoneVisit);
        }

        out.put("awardOnInvoice", "none");
        out.put("whatsappAward", "skipped: no free snack award");
        out.put(
                "freeSnackSkipped",
                "loyalty points "
                        + loyaltyPoints
                        + " (need "
                        + minPointsForAiReward
                        + " for free snack on invoice)");

        if (!milestoneVisit && completedVisits >= regularMinVisits) {
            out.put(
                    "couponEmail",
                    couponService.emailRegularCoupon(
                            user,
                            regularDiscountPercent,
                            "Thanks for being a regular! Use this code on your next visit (staff applies it before your session ends)."));
            out.put("rewardType", "REGULAR_COUPON");
        } else if (!milestoneVisit) {
            out.put("couponEmail", "skipped: not a regular customer yet");
            out.put("rewardType", "NONE");
        }
        return out;
    }

    private Map<String, String> applyFreeSnackReward(
            Invoice invoice, User user, Map<String, String> out, boolean milestoneVisit) {
        AIRecommendation ai = aiRecommendationService.evaluateUser(user.getId());
        String snackName = resolveSnackName(ai);
        userService.deductLoyaltyPointsForFreeSnackReward(user.getId());
        Coupon voucher = couponService.issueFreeSnackVoucher(user.getId(), snackName);
        String award = "Free snack on your next visit: " + snackName + " (see voucher code below)";
        invoice.setAwardDescription(award);
        invoice.setAwardValue(BigDecimal.ZERO);
        invoice.setAwardCouponCode(voucher.getCouponCode());
        invoice.setAwardCouponValidUntil(voucher.getExpirationDate());
        aiRecommendationService.recordRecommendation(user.getId(), ai);
        out.put("awardOnInvoice", award);
        out.put("snackVoucherCode", voucher.getCouponCode());
        out.put("snackVoucherValidUntil", voucher.getExpirationDate().toString());
        out.put("whatsappAward", sendAwardWhatsApp(user, snackName, ai, voucher));
        if (!milestoneVisit) {
            out.put("couponEmail", "skipped: free snack voucher is on the invoice PDF");
        }
        out.put("rewardType", milestoneVisit ? "MILESTONE_AND_FREE_SNACK" : "FREE_SNACK");
        out.put("loyaltyPointsAfterReward", String.valueOf(userService.getInternalLoyaltyPoints(user.getId())));
        return out;
    }

    private static String resolveSnackName(AIRecommendation ai) {
        String name = ai.getRecommendedSnack();
        if (!StringUtils.hasText(name) || name.toLowerCase().contains("no snacks")) {
            return "snack of your choice";
        }
        return name;
    }

    private long finishedVisits(Integer userId) {
        return reservationRepository.countByUserIdAndReservationStatus(userId, "FINISHED");
    }

    private String sendAwardWhatsApp(User user, String snackName, AIRecommendation ai, Coupon voucher) {
        if (!StringUtils.hasText(user.getPhoneNumber())) {
            return "skipped: user has no phone on file";
        }
        try {
            String body =
                    """
                    GG Gaming Lounge — your reward

                    Hi %s! You earned a FREE snack on your next visit: %s

                    Voucher code: %s
                    Valid until: %s

                    %s

                    Show this message or your invoice PDF at the snack counter.
                    """
                            .formatted(
                                    user.getUsername(),
                                    snackName,
                                    voucher.getCouponCode(),
                                    voucher.getExpirationDate(),
                                    ai.getRecommendationReason());
            whatsAppService.sendWhatsAppMessage(user.getPhoneNumber(), body);
            return "Award sent to " + user.getPhoneNumber();
        } catch (ApiException ex) {
            return "failed: " + ex.getMessage();
        }
    }
}
