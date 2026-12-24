package com.campus.activity.repository;

import com.campus.activity.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

public interface UserActivityRepository extends JpaRepository<UserActivity, Long> {
    Optional<UserActivity> findByUserIdAndActivityId(Long userId, Long activityId);
    List<UserActivity> findByUserIdOrderByJoinedAtDesc(Long userId);
    List<UserActivity> findByActivityIdOrderByJoinedAtAsc(Long activityId);
    long countByActivityId(Long activityId);
    boolean existsByUserIdAndActivityId(Long userId, Long activityId);
    @Transactional
    void deleteByActivityId(Long activityId);
    @Query("select ua.activity.id, count(ua.id) from UserActivity ua group by ua.activity.id")
    List<Object[]> countGroupedByActivity();
    @Query("select ua.activity.category, count(ua.id) from UserActivity ua where ua.user.id=:userId group by ua.activity.category order by count(ua.id) desc")
    List<Object[]> favoriteCategories(@Param("userId") Long userId);
}
