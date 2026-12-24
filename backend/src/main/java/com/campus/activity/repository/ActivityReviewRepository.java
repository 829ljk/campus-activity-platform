package com.campus.activity.repository;

import com.campus.activity.model.ActivityReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

public interface ActivityReviewRepository extends JpaRepository<ActivityReview, Long> {
    List<ActivityReview> findByActivityIdOrderByCreatedAtDesc(Long activityId);
    Optional<ActivityReview> findByUserIdAndActivityId(Long userId, Long activityId);
    boolean existsByUserIdAndActivityId(Long userId, Long activityId);
    @Transactional void deleteByActivityId(Long activityId);
}
