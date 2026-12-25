package com.campus.activity.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "activities")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Activity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(nullable = false, length = 40)
    private String category;
    @Column(nullable = false, length = 100)
    private String college;
    @Column(nullable = false)
    private LocalDateTime startTime;
    @Column(nullable = false)
    private LocalDateTime endTime;
    @Column(nullable = false, length = 120)
    private String location;
    @Column(length = 8)
    private String campus;

    public String resolvedCampus() {
        return campus == null ? Campus.infer(location) : campus;
    }

    @Column(nullable = false, length = 120)
    private String organizer;
    @Column(nullable = false, length = 500)
    private String image;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;
    @Column(nullable = false)
    private Integer capacity;
    @Column(length = 500)
    private String sourceUrl;
}

