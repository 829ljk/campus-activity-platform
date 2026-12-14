package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.exception.ApiException;
import com.campus.activity.model.*;
import com.campus.activity.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class ActivityService {
    private final ActivityRepository activities;
    private final UserActivityRepository userActivities;
    private final RecentViewRepository recentViews;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<ActivityResponse> list(Long userId, String keyword, String category, String status, String sort) {
        Map<Long, Long> counts = joinedCounts();
        return activities.findAll().stream()
                .filter(a -> blank(keyword) || a.getTitle().toLowerCase().contains(keyword.trim().toLowerCase())
                        || a.getOrganizer().toLowerCase().contains(keyword.trim().toLowerCase()))
                .filter(a -> blank(category) || a.getCategory().equals(category))
                .filter(a -> blank(status) || activityStatus(a).equals(status))
                .sorted(comparator(sort, counts))
                .map(a -> toResponse(a, userId, counts)).toList();
    }

    @Transactional
    public ActivityResponse detail(Long id, Long userId) {
        Activity activity = requiredActivity(id);
        if (userId != null) {
            User user = userService.required(userId);
            RecentView view = recentViews.findByUserIdAndActivityId(userId, id).orElseGet(RecentView::new);
            view.setUser(user); view.setActivity(activity); view.setViewedAt(LocalDateTime.now());
            recentViews.save(view);
        }
        return toResponse(activity, userId, joinedCounts());
    }

    @Transactional
    public MessageResponse join(Long activityId, Long userId) {
        User user = userService.required(userId);
        Activity activity = requiredActivity(activityId);
        if (!"upcoming".equals(activityStatus(activity))) throw new ApiException(HttpStatus.BAD_REQUEST, "该活动当前不能报名");
        if (userActivities.existsByUserIdAndActivityId(userId, activityId))
            return new MessageResponse(activity.getSourceUrl() == null ? "你已报名该活动" : "已加入个人计划");
        if (userActivities.countByActivityId(activityId) >= activity.getCapacity()) throw new ApiException(HttpStatus.CONFLICT, "活动名额已满");
        userActivities.save(UserActivity.builder().user(user).activity(activity).build());
        return new MessageResponse(activity.getSourceUrl() == null ? "报名成功" : "已加入个人计划；官网活动报名请查看原文");
    }

    @Transactional
    public MessageResponse cancel(Long activityId, Long userId) {
        UserActivity relation = userActivities.findByUserIdAndActivityId(userId, activityId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "未找到报名记录"));
        userActivities.delete(relation);
        return new MessageResponse(relation.getActivity().getSourceUrl() == null ? "已取消报名" : "已移出个人计划");
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> mine(Long userId) {
        userService.required(userId);
        Map<Long, Long> counts = joinedCounts();
        return userActivities.findByUserIdOrderByJoinedAtDesc(userId).stream()
                .map(ua -> toResponse(ua.getActivity(), userId, counts)).toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> recent(Long userId) {
        userService.required(userId);
        Map<Long, Long> counts = joinedCounts();
        return recentViews.findTop6ByUserIdOrderByViewedAtDesc(userId).stream()
                .map(v -> toResponse(v.getActivity(), userId, counts)).toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> recommendations(Long userId) {
        userService.required(userId);
        Map<Long, Long> counts = joinedCounts();
        Set<Long> joinedIds = userActivities.findByUserIdOrderByJoinedAtDesc(userId).stream()
                .map(ua -> ua.getActivity().getId()).collect(Collectors.toSet());
        String favorite = userActivities.favoriteCategories(userId).stream().findFirst()
                .map(row -> (String) row[0]).orElse(null);
        return activities.findAll().stream().filter(a -> !joinedIds.contains(a.getId()))
                .filter(a -> "upcoming".equals(activityStatus(a)))
                .sorted(Comparator.<Activity>comparingInt(a -> Objects.equals(a.getCategory(), favorite) ? 0 : 1)
                        .thenComparing(a -> -counts.getOrDefault(a.getId(), 0L)))
                .limit(4).map(a -> toResponse(a, userId, counts)).toList();
    }

    @Transactional(readOnly = true)
    public StatsResponse stats(Long userId) {
        List<Activity> all = activities.findAll();
        long mine = userId == null ? 0 : userActivities.findByUserIdOrderByJoinedAtDesc(userId).size();
        Map<String, Long> categories = all.stream().collect(Collectors.groupingBy(Activity::getCategory, Collectors.counting()));
        return new StatsResponse(all.size(), mine, all.stream().filter(a -> "upcoming".equals(activityStatus(a))).count(),
                categories.entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed())
                        .map(e -> new CategoryCount(e.getKey(), e.getValue())).toList());
    }

    private Activity requiredActivity(Long id) {
        return activities.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "活动不存在"));
    }
    private Map<Long, Long> joinedCounts() {
        return userActivities.countGroupedByActivity().stream().collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
    }
    private ActivityResponse toResponse(Activity a, Long userId, Map<Long,Long> counts) {
        return new ActivityResponse(a.getId(),a.getTitle(),a.getCategory(),a.getCollege(),a.getStartTime(),a.getEndTime(),
                a.getLocation(),a.getOrganizer(),a.getImage(),a.getDescription(),a.getCapacity(),counts.getOrDefault(a.getId(),0L),
                userId != null && userActivities.existsByUserIdAndActivityId(userId,a.getId()),activityStatus(a),a.getSourceUrl());
    }
    private String activityStatus(Activity a) {
        LocalDateTime now = LocalDateTime.now();
        if (a.getEndTime().isBefore(now)) return "ended";
        if (a.getStartTime().isBefore(now)) return "ongoing";
        return "upcoming";
    }
    private Comparator<Activity> comparator(String sort, Map<Long,Long> counts) {
        if ("popular".equals(sort)) return Comparator.comparing((Activity a) -> counts.getOrDefault(a.getId(),0L)).reversed();
        if ("latest".equals(sort)) return Comparator.comparing(Activity::getStartTime).reversed();
        return Comparator.comparing(Activity::getStartTime);
    }
    private boolean blank(String text) { return text == null || text.isBlank(); }
}

