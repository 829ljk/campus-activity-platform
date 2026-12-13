package com.campus.activity.repository;

import com.campus.activity.model.RecentView;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface RecentViewRepository extends JpaRepository<RecentView, Long> {
    Optional<RecentView> findByUserIdAndActivityId(Long userId, Long activityId);
    List<RecentView> findTop6ByUserIdOrderByViewedAtDesc(Long userId);
    void deleteByActivityId(Long activityId);
}
