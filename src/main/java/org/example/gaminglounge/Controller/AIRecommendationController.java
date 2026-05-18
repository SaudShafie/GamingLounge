package org.example.gaminglounge.Controller;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Service.AIRecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai-recommendation")
@RequiredArgsConstructor
public class AIRecommendationController {

    private final AIRecommendationService aiRecommendationService;

    @PostMapping("/generate/{userId}/staff/{staffUserId}")
    public ResponseEntity<?> generate(@PathVariable Integer userId, @PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(aiRecommendationService.generateRecommendation(userId, staffUserId));
    }

    @GetMapping("/preview/{userId}")
    public ResponseEntity<?> preview(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(aiRecommendationService.previewRecommendation(userId));
    }

    @GetMapping("/user/{userId}/latest")
    public ResponseEntity<?> latest(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(aiRecommendationService.getLatestByUser(userId));
    }

    @GetMapping("/user/{userId}/history")
    public ResponseEntity<?> history(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(aiRecommendationService.getRecommendationsByUser(userId));
    }
}
