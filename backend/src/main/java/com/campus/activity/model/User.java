package com.campus.activity.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String username;
    @Column(nullable = false)
    private String passwordHash;
    @Column(nullable = false, length = 40)
    private String name;
    @Column(length = 80)
    private String college;
    @Column(length = 40)
    private String studentNo;
    @Column(length = 80)
    private String email;
    @Column(length = 30)
    private String phone;
    @Column(length = 255)
    private String bio;
    @Column(length = 20)
    @Builder.Default
    private String role = "STUDENT";
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (role == null) role = "STUDENT";
    }
}

