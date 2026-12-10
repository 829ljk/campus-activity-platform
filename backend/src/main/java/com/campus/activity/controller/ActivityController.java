package com.campus.activity.controller;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.service.ActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class ActivityController {
    private final ActivityService service;

    @GetMapping("/activities")
    public List<ActivityResponse> list(@RequestHeader(value="X-User-Id", required=false) Long userId,
            @RequestParam(required=false) String keyword, @RequestParam(required=false) String category,
            @RequestParam(required=false) String status, @RequestParam(required=false, defaultValue="soon") String sort) {
        return service.list(userId, keyword, category, status, sort);
    }
    @GetMapping("/activities/{id}") public ActivityResponse detail(@PathVariable Long id,
            @RequestHeader(value="X-User-Id", required=false) Long userId) { return service.detail(id,userId); }
    @PostMapping("/activities/{id}/join") public MessageResponse join(@PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) { return service.join(id,userId); }
    @DeleteMapping("/activities/{id}/join") public MessageResponse cancel(@PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) { return service.cancel(id,userId); }
    @GetMapping("/me/activities") public List<ActivityResponse> mine(@RequestHeader("X-User-Id") Long userId) { return service.mine(userId); }
    @GetMapping("/me/recent") public List<ActivityResponse> recent(@RequestHeader("X-User-Id") Long userId) { return service.recent(userId); }
    @GetMapping("/me/recommendations") public List<ActivityResponse> recommendations(@RequestHeader("X-User-Id") Long userId) { return service.recommendations(userId); }
    @GetMapping("/stats") public StatsResponse stats(@RequestHeader(value="X-User-Id", required=false) Long userId) { return service.stats(userId); }
}
