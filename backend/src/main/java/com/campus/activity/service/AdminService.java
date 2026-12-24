package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.exception.ApiException;
import com.campus.activity.model.Activity;
import com.campus.activity.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class AdminService {
    private final ActivityRepository activities;
    private final UserActivityRepository registrations;
    private final RecentViewRepository views;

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
        registrations.deleteByActivityId(id);
        views.deleteByActivityId(id);
        activities.delete(activity);
    }
}
