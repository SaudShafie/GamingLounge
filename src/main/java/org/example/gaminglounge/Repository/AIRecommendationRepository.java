package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.AIRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AIRecommendationRepository extends JpaRepository<AIRecommendation, Integer> {

    AIRecommendation findAIRecommendationById(Integer id);

    AIRecommendation findFirstByUserIdOrderByGeneratedAtDesc(Integer userId);

    List<AIRecommendation> findByUserIdOrderByGeneratedAtDesc(Integer userId);

    List<AIRecommendation> findByUserIdAndRewardEligibleTrueOrderByGeneratedAtDesc(Integer userId);
}
