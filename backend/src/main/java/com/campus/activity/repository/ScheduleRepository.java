package com.campus.activity.repository;

import com.campus.activity.model.ScheduleEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<ScheduleEntry,Long> {
    List<ScheduleEntry> findByOwnerIdOrderByStartTime(Long ownerId);
    long deleteByIdAndOwnerId(Long id, Long ownerId);
}
