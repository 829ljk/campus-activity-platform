package com.campus.activity.controller;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.service.ActivityService;
import com.campus.activity.service.SessionService;
import com.campus.activity.service.ActivityReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class ActivityController {
    private final ActivityService service;
    private final SessionService sessions;
    private final ActivityReviewService reviews;

    @GetMapping("/activities/{id}/reviews") public ReviewOverview reviews(@PathVariable Long id,
            @RequestHeader(value="Authorization", required=false) String authorization) {
        return reviews.overview(id, sessions.optionalId(authorization));
    }
    @PostMapping("/activities/{id}/reviews") public MessageResponse review(@PathVariable Long id,
            @RequestHeader("Authorization") String authorization, @Valid @RequestBody ReviewRequest request) {
        return reviews.save(id, sessions.requireRole(authorization,"STUDENT").getId(), request);
    }

    @GetMapping("/activities")
    public List<ActivityResponse> list(@RequestHeader(value="Authorization", required=false) String authorization,
            @RequestParam(required=false) String keyword, @RequestParam(required=false) String category,
            @RequestParam(required=false) String campus, @RequestParam(required=false) String status, @RequestParam(required=false, defaultValue="soon") String sort) {
        return service.list(sessions.optionalId(authorization), keyword, category, status, sort, campus);
    }
    @GetMapping("/activities/{id}") public ActivityResponse detail(@PathVariable Long id,
            @RequestHeader(value="Authorization", required=false) String authorization) {
        return service.detail(id,sessions.optionalId(authorization));
    }
    @PostMapping("/activities/{id}/join") public MessageResponse join(@PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        return service.join(id,sessions.requireRole(authorization,"STUDENT").getId());
    }
    @DeleteMapping("/activities/{id}/join") public MessageResponse cancel(@PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        return service.cancel(id,sessions.requireRole(authorization,"STUDENT").getId());
    }
    @GetMapping("/me/activities") public List<ActivityResponse> mine(@RequestHeader("Authorization") String authorization) {
        return service.mine(sessions.requireRole(authorization,"STUDENT").getId());
    }
    @GetMapping("/me/recent") public List<ActivityResponse> recent(@RequestHeader("Authorization") String authorization) {
        return service.recent(sessions.requireRole(authorization,"STUDENT").getId());
    }
    @GetMapping("/me/recommendations") public List<ActivityResponse> recommendations(@RequestHeader("Authorization") String authorization) {
        return service.recommendations(sessions.requireRole(authorization,"STUDENT").getId());
    }
    @GetMapping("/stats") public StatsResponse stats(@RequestHeader(value="Authorization", required=false) String authorization) {
        return service.stats(sessions.optionalId(authorization));
    }
}
