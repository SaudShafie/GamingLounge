package org.example.gaminglounge.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.AIRecommendation;
import org.example.gaminglounge.Model.Reservation;
import org.example.gaminglounge.Model.Snack;
import org.example.gaminglounge.Model.SnackOrder;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Repository.AIRecommendationRepository;
import org.example.gaminglounge.Repository.ReservationRepository;
import org.example.gaminglounge.Repository.SnackOrderRepository;
import org.example.gaminglounge.Repository.SnackRepository;
import org.example.gaminglounge.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// AI snack picks and free-reward hints (OpenAI or simple fallback).
@Service
@RequiredArgsConstructor
public class AIRecommendationService {

    private static final String SYSTEM_PROMPT =
            """
            You recommend snacks for a gaming lounge customer.
            Reply with ONLY valid JSON, no markdown:
            {"recommendedSnack":"name from menu","rewardEligible":true or false,"recommendationReason":"one short sentence"}
            rewardEligible=true only for clearly loyal customers (many visits or snack orders).
            recommendedSnack must be an exact snack name from the menu list.
            """;

    private final AIRecommendationRepository aiRecommendationRepository;
    private final UserRepository userRepository;
    private final SnackOrderRepository snackOrderRepository;
    private final ReservationRepository reservationRepository;
    private final SnackRepository snackRepository;
    private final OpineAiService opineAiService;
    private final UserService userService;
    private final ObjectMapper json = new ObjectMapper();

    @Value("${gaminglounge.loyalty.min-points-for-ai-reward:30}")
    private int minPointsForAiReward;

    public AIRecommendation findAIRecommendationById(Integer id) {
        AIRecommendation recommendation = aiRecommendationRepository.findAIRecommendationById(id);
        if (recommendation == null) {
            throw new ApiException("AI recommendation not found");
        }
        return recommendation;
    }

    public List<AIRecommendation> getRecommendationsByUser(Integer userId) {
        requireUser(userId);
        List<AIRecommendation> list = aiRecommendationRepository.findByUserIdOrderByGeneratedAtDesc(userId);
        if (list.isEmpty()) {
            throw new ApiException("No recommendations found for this user");
        }
        return list;
    }

    public AIRecommendation getLatestByUser(Integer userId) {
        requireUser(userId);
        AIRecommendation latest = aiRecommendationRepository.findFirstByUserIdOrderByGeneratedAtDesc(userId);
        if (latest == null) {
            throw new ApiException("No recommendations found for this user");
        }
        return latest;
    }

    public Map<String, Object> generateRecommendation(Integer userId, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        User user = requireUser(userId);
        AIRecommendation saved = aiRecommendationRepository.save(evaluate(user));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("recommendation", saved);
        response.put("analysis", customerSummary(user));
        response.put("engineType", opineAiService.isConfigured() ? "OPENAI" : "FALLBACK");
        return response;
    }

    public AIRecommendation evaluateUser(Integer userId) {
        return evaluate(requireUser(userId));
    }

    public User findUserForReward(Integer userId) {
        return requireUser(userId);
    }

    public void recordRecommendation(Integer userId, AIRecommendation recommendation) {
        recommendation.setUserId(userId);
        if (recommendation.getGeneratedAt() == null) {
            recommendation.setGeneratedAt(LocalDateTime.now());
        }
        aiRecommendationRepository.save(recommendation);
    }

    public Map<String, Object> previewRecommendation(Integer userId) {
        User user = requireUser(userId);
        AIRecommendation result = evaluate(user);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("recommendedSnack", result.getRecommendedSnack());
        response.put("rewardEligible", result.getRewardEligible());
        response.put("recommendationReason", result.getRecommendationReason());
        response.put("analysis", customerSummary(user));
        response.put("engineType", opineAiService.isConfigured() ? "OPENAI" : "FALLBACK");
        response.put("persisted", false);
        return response;
    }

    private AIRecommendation evaluate(User user) {
        List<SnackOrder> orders = snackOrderRepository.findByUserId(user.getId());
        List<Snack> menu = snackRepository.findAll().stream().filter(this::inStock).toList();

        if (!opineAiService.isConfigured()) {
            return fallback(user.getId(), menu, orders.size());
        }

        try {
            String reply = opineAiService.chat(SYSTEM_PROMPT, buildUserPrompt(user, orders, menu));
            return parseAiReply(user.getId(), reply, menu);
        } catch (ApiException ex) {
            AIRecommendation fb = fallback(user.getId(), menu, orders.size());
            fb.setRecommendationReason(fb.getRecommendationReason() + " (" + ex.getMessage() + ")");
            return fb;
        }
    }

    private String buildUserPrompt(User user, List<SnackOrder> orders, List<Snack> menu) {
        long finished =
                reservationRepository.findByUserId(user.getId()).stream()
                        .filter(r -> "FINISHED".equals(r.getReservationStatus()))
                        .count();
        String menuNames =
                menu.stream().map(Snack::getSnackName).collect(Collectors.joining(", "));
        String pastOrders =
                orders.isEmpty()
                        ? "none"
                        : orders.stream()
                                .map(o -> "#" + o.getSnackId() + " x" + o.getQuantity())
                                .limit(15)
                                .collect(Collectors.joining(", "));

        return """
                Customer id=%s, internalVisitScore=%s, totalSpent=%s
                Finished visits: %d, past snack orders: %s
                Available snacks: %s
                """
                .formatted(
                        user.getId(),
                        userService.getInternalLoyaltyPoints(user.getId()),
                        user.getTotalSpent(),
                        finished,
                        pastOrders,
                        menuNames.isEmpty() ? "none in stock" : menuNames);
    }

    private AIRecommendation parseAiReply(Integer userId, String reply, List<Snack> menu) {
        try {
            String jsonText = extractJson(reply);
            JsonNode node = json.readTree(jsonText);
            String snack = node.path("recommendedSnack").asText("").trim();
            boolean reward = node.path("rewardEligible").asBoolean(false);
            String reason = node.path("recommendationReason").asText("AI recommendation").trim();
            if (!StringUtils.hasText(snack)) {
                return fallback(userId, menu, 0);
            }
            return toRecommendation(userId, snack, reward, reason);
        } catch (Exception e) {
            return fallback(userId, menu, 0);
        }
    }

    private static String extractJson(String reply) {
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return reply.substring(start, end + 1);
        }
        return reply;
    }

    private AIRecommendation fallback(Integer userId, List<Snack> menu, int orderCount) {
        String snack = menu.isEmpty() ? "No snacks in stock" : menu.get(0).getSnackName();
        int visitScore = userService.getInternalLoyaltyPoints(userId);
        boolean reward = visitScore >= minPointsForAiReward || orderCount >= 6;
        String reason =
                opineAiService.isConfigured()
                        ? "Could not parse AI response; using default."
                        : "Set OPENAI_API_KEY for AI recommendations.";
        return toRecommendation(userId, snack, reward, reason);
    }

    private static AIRecommendation toRecommendation(
            Integer userId, String snack, boolean rewardEligible, String reason) {
        AIRecommendation recommendation = new AIRecommendation();
        recommendation.setUserId(userId);
        recommendation.setRecommendedSnack(snack);
        recommendation.setRewardEligible(rewardEligible);
        recommendation.setRecommendationReason(reason);
        recommendation.setGeneratedAt(LocalDateTime.now());
        return recommendation;
    }

    private Map<String, Object> customerSummary(User user) {
        List<SnackOrder> orders = snackOrderRepository.findByUserId(user.getId());
        List<Reservation> reservations = reservationRepository.findByUserId(user.getId());
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("userId", user.getId());
        summary.put("totalSpent", user.getTotalSpent());
        summary.put("snackOrderCount", orders.size());
        summary.put(
                "finishedReservations",
                reservations.stream().filter(r -> "FINISHED".equals(r.getReservationStatus())).count());
        return summary;
    }

    private boolean inStock(Snack s) {
        return "AVAILABLE".equalsIgnoreCase(s.getAvailabilityStatus())
                && s.getQuantity() != null
                && s.getQuantity() > 0;
    }

    private User requireUser(Integer userId) {
        User user = userRepository.findUserById(userId);
        if (user == null) {
            throw new ApiException("User not found");
        }
        return user;
    }
}
