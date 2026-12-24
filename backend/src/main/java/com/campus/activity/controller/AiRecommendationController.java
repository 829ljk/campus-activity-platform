package com.campus.activity.controller;

import com.campus.activity.dto.ApiDtos.AiRecommendationRequest;
import com.campus.activity.dto.ApiDtos.AiRecommendationResponse;
import com.campus.activity.service.AiRecommendationService;
import com.campus.activity.service.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiRecommendationController {
    private final AiRecommendationService recommendations;
    private final SessionService sessions;

    @PostMapping("/recommendations")
    public AiRecommendationResponse recommend(@RequestHeader("Authorization") String authorization,
                                              @Valid @RequestBody AiRecommendationRequest request) {
        Long userId = sessions.requireRole(authorization, "STUDENT").getId();
        return recommendations.recommend(userId, request.preference());
    }
}
