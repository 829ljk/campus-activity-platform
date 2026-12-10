package com.campus.activity.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record RegisterRequest(@NotBlank @Size(min=3,max=40) String username,
                                  @NotBlank @Size(min=6,max=60) String password,
                                  @NotBlank @Size(max=40) String name,
                                  @Size(max=80) String college,
                                  @Size(max=40) String studentNo) {}
    public record AuthResponse(Long userId, String username, String name) {}
    public record ProfileResponse(Long id, String username, String name, String college,
                                  String studentNo, String email, String phone, String bio) {}
    public record ProfileUpdateRequest(@NotBlank @Size(max=40) String name,
                                       @Size(max=80) String college,
                                       @Size(max=40) String studentNo,
                                       @Email @Size(max=80) String email,
                                       @Size(max=30) String phone,
                                       @Size(max=255) String bio) {}
    public record ActivityResponse(Long id, String title, String category, String college,
                                   LocalDateTime startTime, LocalDateTime endTime, String location,
                                   String organizer, String image, String description, Integer capacity,
                                   long joinedCount, boolean joined, String status) {}
    public record StatsResponse(long activityCount, long joinedCount, long upcomingCount,
                                List<CategoryCount> categories) {}
    public record CategoryCount(String category, long count) {}
    public record MessageResponse(String message) {}
}

