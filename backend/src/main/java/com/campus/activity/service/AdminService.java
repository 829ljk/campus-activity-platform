package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.exception.ApiException;
import com.campus.activity.model.Activity;
import com.campus.activity.model.Campus;
import com.campus.activity.model.UserActivity;
import com.campus.activity.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service @RequiredArgsConstructor
public class AdminService {
    private final ActivityRepository activities;
    private final UserActivityRepository registrations;
    private final RecentViewRepository views;
    private final ActivityReviewRepository reviews;

    @Transactional(readOnly = true)
    public List<ParticipantResponse> participants(Long activityId) {
        if (!activities.existsById(activityId)) throw new ApiException(HttpStatus.NOT_FOUND, "活动不存在");
        return registrations.findByActivityIdOrderByJoinedAtAsc(activityId).stream()
                .map(ua -> new ParticipantResponse(ua.getUser().getId(), ua.getUser().getName(),
                        ua.getUser().getStudentNo(), ua.getJoinedAt(), ua.getCompletedAt())).toList();
    }

    @Transactional
    public MessageResponse setCompletion(Long activityId, Long userId, boolean completed) {
        Activity activity = activities.findById(activityId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "活动不存在"));
        if (!activity.getEndTime().isBefore(LocalDateTime.now()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "活动结束后才能确认完成情况");
        UserActivity registration = registrations.findByUserIdAndActivityId(userId, activityId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "未找到该学生的报名记录"));
        if (!completed && reviews.existsByUserIdAndActivityId(userId, activityId))
            throw new ApiException(HttpStatus.CONFLICT, "该学生已发表评价，不能直接撤销完成状态");
        registration.setCompletedAt(completed ? LocalDateTime.now() : null);
        registrations.save(registration);
        return new MessageResponse(completed ? "已确认完成" : "已撤销完成确认");
    }

    @Transactional
    public Activity save(Long id, ActivitySaveRequest request) {
        if (!request.endTime().isAfter(request.startTime()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "结束时间必须晚于开始时间");
        Activity activity = id == null ? new Activity() : activities.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "活动不存在"));
        if (id != null && registrations.countByActivityId(id) > request.capacity())
            throw new ApiException(HttpStatus.BAD_REQUEST, "名额不能小于当前报名人数");
        activity.setTitle(request.title());
        activity.setCategory(request.category());
        activity.setCollege(request.college());
        activity.setStartTime(request.startTime());
        activity.setEndTime(request.endTime());
        activity.setLocation(request.location());
        String inferred = Campus.infer(request.location());
        if (inferred != null && request.campus() != null && !inferred.equals(request.campus()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "活动地点与所选校区不一致，请核对");
        activity.setCampus(request.campus());
        activity.setOrganizer(request.organizer());
        activity.setImage(request.image());
        activity.setDescription(request.description());
        activity.setCapacity(request.capacity());
        if (request.sourceUrl() != null && !request.sourceUrl().isBlank()) {
            if (!OfficialSourceUrlPolicy.isAcceptedIntakeUrl(request.sourceUrl()))
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "来源链接必须是华东师范大学官方页面，或学校官方栏目转发的微信原文");
            if ((id == null || !request.sourceUrl().equals(activity.getSourceUrl()))
                    && activities.existsBySourceUrl(request.sourceUrl()))
                throw new ApiException(HttpStatus.CONFLICT, "这条官网通知已经发布");
        }
        activity.setSourceUrl(request.sourceUrl() == null || request.sourceUrl().isBlank() ? null : request.sourceUrl());
        return activities.save(activity);
    }

    @Transactional
    public void delete(Long id) {
        Activity activity = activities.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "活动不存在"));
        reviews.deleteByActivityId(id);
        registrations.deleteByActivityId(id);
        views.deleteByActivityId(id);
        activities.delete(activity);
    }
}
