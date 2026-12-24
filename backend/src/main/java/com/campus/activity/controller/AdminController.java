package com.campus.activity.controller;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor
public class AdminController {
    private final SessionService sessions;
    private final ActivityService activityService;
    private final AdminService adminService;
    private final EcnuNoticeService notices;

    @GetMapping("/official-notices")
    public List<OfficialNoticeCandidate> officialNotices(@RequestHeader("Authorization") String authorization) {
        sessions.requireRole(authorization, "ADMIN");
        return notices.preview();
    }

    @GetMapping("/activities")
    public List<ActivityResponse> activities(@RequestHeader("Authorization") String authorization) {
        sessions.requireRole(authorization, "ADMIN");
        return activityService.list(null, null, null, null, "soon");
    }

    @PostMapping("/activities")
    public MessageResponse create(@RequestHeader("Authorization") String authorization,
                                  @Valid @RequestBody ActivitySaveRequest request) {
        sessions.requireRole(authorization, "ADMIN");
        adminService.save(null, request);
        return new MessageResponse("活动已创建");
    }

    @PutMapping("/activities/{id}")
    public MessageResponse update(@RequestHeader("Authorization") String authorization, @PathVariable Long id,
                                  @Valid @RequestBody ActivitySaveRequest request) {
        sessions.requireRole(authorization, "ADMIN");
        adminService.save(id, request);
        return new MessageResponse("活动已更新");
    }

    @DeleteMapping("/activities/{id}")
    public MessageResponse delete(@RequestHeader("Authorization") String authorization, @PathVariable Long id) {
        sessions.requireRole(authorization, "ADMIN");
        adminService.delete(id);
        return new MessageResponse("活动已删除");
    }

    @GetMapping("/activities/{id}/participants")
    public List<ParticipantResponse> participants(@RequestHeader("Authorization") String authorization,
                                                  @PathVariable Long id) {
        sessions.requireRole(authorization, "ADMIN");
        return adminService.participants(id);
    }

    @PutMapping("/activities/{id}/participants/{userId}/completion")
    public MessageResponse complete(@RequestHeader("Authorization") String authorization,
                                    @PathVariable Long id, @PathVariable Long userId,
                                    @RequestBody CompletionRequest request) {
        sessions.requireRole(authorization, "ADMIN");
        return adminService.setCompletion(id, userId, request.completed());
    }
}
