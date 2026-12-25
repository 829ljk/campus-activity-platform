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
    public record AuthResponse(Long userId, String username, String name, String role, String token) {}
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
                                   long joinedCount, boolean joined, boolean completed, String status, String sourceUrl, String campus) {}
    public record ParticipantResponse(Long userId, String name, String studentNo,
                                      LocalDateTime joinedAt, LocalDateTime completedAt) {}
    public record CompletionRequest(boolean completed) {}
    public record ReviewRequest(@NotNull @Min(1) @Max(5) Integer rating,
                                @NotBlank @Size(max=500) String comment) {}
    public record ReviewResponse(Long id, String author, int rating,
                                 String comment, LocalDateTime createdAt) {}
    public record ReviewOverview(double averageRating, int count, boolean canReview,
                                 ReviewResponse myReview, List<ReviewResponse> reviews) {}
    public record StatsResponse(long activityCount, long joinedCount, long upcomingCount,
                                List<CategoryCount> categories) {}
    public record CategoryCount(String category, long count) {}
    public record MessageResponse(String message) {}
    public record ActivitySaveRequest(@NotBlank @Size(max=120) String title,
                                      @NotBlank @Size(max=40) String category,
                                      @NotBlank @Size(max=100) String college,
                                      @NotNull LocalDateTime startTime,
                                      @NotNull LocalDateTime endTime,
                                      @NotBlank @Size(max=120) String location,
                                      @NotBlank @Size(max=120) String organizer,
                                      @NotBlank @Size(max=500) String image,
                                      @NotBlank String description,
                                      @NotNull @Min(1) Integer capacity,
                                      @Size(max=500) String sourceUrl,
                                      @Pattern(regexp="普陀|闵行|临港", message="请选择有效校区") String campus) {}
    public record OfficialNoticeCandidate(String title, String sourceUrl, String sourceName,
                                          String category, String startTime, String location,
                                          String organizer, String description, String image,
                                          boolean imported) {
        public String getCampus() { return com.campus.activity.model.Campus.infer(location); }
    }

    public record AiRecommendationRequest(@NotBlank @Size(max=500) String preference) {}
    public record AiRecommendationItem(ActivityResponse activity, String reason, int score) {}
    public record AiRecommendationResponse(String provider, String summary,
                                           List<AiRecommendationItem> items, String notice) {}
}
