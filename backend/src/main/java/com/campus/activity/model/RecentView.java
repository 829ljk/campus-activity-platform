package com.campus.activity.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "recent_views", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "activity_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecentView {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;
    @Column(nullable = false)
    private LocalDateTime viewedAt;
}

