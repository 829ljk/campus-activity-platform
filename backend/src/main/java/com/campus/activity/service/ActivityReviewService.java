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
import java.util.List;

@Service @RequiredArgsConstructor
public class ActivityReviewService {
    private final ActivityRepository activities;
    private final UserActivityRepository registrations;
    private final ActivityReviewRepository reviews;
    private final UserService users;

    @Transactional(readOnly = true)
    public ReviewOverview overview(Long activityId, Long userId) {
        Activity activity = requiredActivity(activityId);
        List<ActivityReview> all = reviews.findByActivityIdOrderByCreatedAtDesc(activityId);
        ReviewResponse mine = userId == null ? null : reviews.findByUserIdAndActivityId(userId, activityId)
                .map(this::toResponse).orElse(null);
        boolean canReview = userId != null && activity.getEndTime().isBefore(LocalDateTime.now())
                && registrations.findByUserIdAndActivityId(userId, activityId)
                .map(ua -> ua.getCompletedAt() != null).orElse(false);
        double average = all.stream().mapToInt(ActivityReview::getRating).average().orElse(0);
        return new ReviewOverview(Math.round(average * 10) / 10.0, all.size(), canReview, mine,
                all.stream().map(this::toResponse).toList());
    }

    @Transactional
    public MessageResponse save(Long activityId, Long userId, ReviewRequest request) {
        Activity activity = requiredActivity(activityId);
        if (!activity.getEndTime().isBefore(LocalDateTime.now()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "活动结束后才能评价");
        UserActivity registration = registrations.findByUserIdAndActivityId(userId, activityId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "只有经确认完成活动的学生可以评价"));
        if (registration.getCompletedAt() == null)
            throw new ApiException(HttpStatus.FORBIDDEN, "请等待管理员确认活动完成后再评价");
        ActivityReview review = reviews.findByUserIdAndActivityId(userId, activityId).orElseGet(ActivityReview::new);
        review.setUser(users.required(userId));
        review.setActivity(activity);
        review.setRating(request.rating());
        review.setComment(request.comment().trim());
        reviews.save(review);
        return new MessageResponse("评价已保存");
    }

    private Activity requiredActivity(Long activityId) {
        return activities.findById(activityId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "活动不存在"));
    }

    private ReviewResponse toResponse(ActivityReview review) {
        return new ReviewResponse(review.getId(), "参与同学", review.getRating(),
                review.getComment(), review.getCreatedAt());
    }
}
