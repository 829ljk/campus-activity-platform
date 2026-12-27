package com.campus.activity.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name="schedule_entries", uniqueConstraints=@UniqueConstraint(columnNames={"owner_id","kind","title","starts_at","ends_at"}))
@Getter @Setter @NoArgsConstructor
public class ScheduleEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="owner_id",nullable=false) private Long ownerId;
    @Column(nullable=false,length=12) private String kind;
    @Column(nullable=false,length=120) private String title;
    @Column(name="starts_at",nullable=false) private LocalDateTime startTime;
    @Column(name="ends_at",nullable=false) private LocalDateTime endTime;
    @Column(length=10) private String campus;
    @Column(length=160) private String location;
    @Column(length=100) private String teacher;
    @Column(length=30) private String seat;
}
