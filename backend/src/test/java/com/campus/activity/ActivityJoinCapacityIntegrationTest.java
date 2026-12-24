package com.campus.activity;

import com.campus.activity.dto.ApiDtos.MessageResponse;
import com.campus.activity.exception.ApiException;
import com.campus.activity.model.Activity;
import com.campus.activity.model.User;
import com.campus.activity.repository.ActivityRepository;
import com.campus.activity.repository.UserActivityRepository;
import com.campus.activity.repository.UserRepository;
import com.campus.activity.service.ActivityService;
import com.campus.activity.service.SessionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ActivityJoinCapacityIntegrationTest {
    @Autowired ActivityService activityService;
    @Autowired ActivityRepository activities;
    @Autowired UserRepository users;
    @Autowired UserActivityRepository registrations;
    @Autowired SessionService sessions;
    @Autowired MockMvc mvc;

    private final List<Long> activityIds = new ArrayList<>();
    private final List<Long> userIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        activityIds.forEach(registrations::deleteByActivityId);
        activityIds.forEach(activities::deleteById);
        userIds.forEach(users::deleteById);
        activityIds.clear();
        userIds.clear();
    }

    @Test
    void fullActivityRejectsFurtherSubmissionWithConflict() throws Exception {
        Activity activity = createActivity(1);
        User first = createUser();
        User second = createUser();

        assertEquals("报名成功", activityService.join(activity.getId(), first.getId()).message());

        String secondToken = sessions.issue(second);
        mvc.perform(post("/api/activities/{id}/join", activity.getId())
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("活动名额已满"));

        assertEquals(1, registrations.countByActivityId(activity.getId()));
        assertTrue(registrations.existsByUserIdAndActivityId(first.getId(), activity.getId()));
        assertFalse(registrations.existsByUserIdAndActivityId(second.getId(), activity.getId()));

        MessageResponse duplicate = activityService.join(activity.getId(), first.getId());
        assertEquals("你已报名该活动", duplicate.message());
        assertEquals(1, registrations.countByActivityId(activity.getId()));
    }

    @Test
    void manyStudentsRacingForLastSlotProduceExactlyOneRegistration() throws Exception {
        Activity activity = createActivity(1);
        int studentCount = 8;
        List<User> students = new ArrayList<>();
        for (int i = 0; i < studentCount; i++) students.add(createUser());

        List<JoinOutcome> outcomes = submitTogether(studentCount, index ->
                activityService.join(activity.getId(), students.get(index).getId()));

        long successful = outcomes.stream().filter(JoinOutcome::success).count();
        long fullRejections = outcomes.stream().filter(outcome -> !outcome.success()
                && outcome.status() == HttpStatus.CONFLICT
                && "活动名额已满".equals(outcome.message())).count();

        assertEquals(1, successful);
        assertEquals(studentCount - 1, fullRejections);
        assertEquals(1, registrations.countByActivityId(activity.getId()));
        assertEquals(1, students.stream().filter(student ->
                registrations.existsByUserIdAndActivityId(student.getId(), activity.getId())).count());
    }

    @Test
    void sameStudentRepeatedlyClickingJoinRemainsIdempotent() throws Exception {
        Activity activity = createActivity(1);
        User student = createUser();

        List<JoinOutcome> outcomes = submitTogether(6, ignored ->
                activityService.join(activity.getId(), student.getId()));

        assertEquals(6, outcomes.size());
        assertTrue(outcomes.stream().allMatch(JoinOutcome::success));
        assertEquals(1, outcomes.stream().filter(outcome -> "报名成功".equals(outcome.message())).count());
        assertEquals(5, outcomes.stream().filter(outcome -> "你已报名该活动".equals(outcome.message())).count());
        assertEquals(1, registrations.countByActivityId(activity.getId()));
    }

    private List<JoinOutcome> submitTogether(int taskCount, JoinTask task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(taskCount);
        CountDownLatch ready = new CountDownLatch(taskCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<JoinOutcome>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < taskCount; i++) {
                int index = i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    try {
                        MessageResponse response = task.join(index);
                        return new JoinOutcome(true, null, response.message());
                    } catch (ApiException exception) {
                        return new JoinOutcome(false, exception.getStatus(), exception.getMessage());
                    }
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发任务未能在限定时间内就绪");
            start.countDown();
            List<JoinOutcome> outcomes = new ArrayList<>();
            for (Future<JoinOutcome> future : futures) outcomes.add(future.get(20, TimeUnit.SECONDS));
            return outcomes;
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Activity createActivity(int capacity) {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withNano(0);
        Activity activity = Activity.builder()
                .title("容量并发测试-" + UUID.randomUUID()).category("测试").college("全校")
                .startTime(start).endTime(start.plusHours(2)).location("测试教室").organizer("自动化测试")
                .image("https://example.com/capacity-test.jpg").description("测试满额与并发报名")
                .capacity(capacity).build();
        Activity saved = activities.saveAndFlush(activity);
        activityIds.add(saved.getId());
        return saved;
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 12);
        User user = users.saveAndFlush(User.builder()
                .username("capacity-" + suffix).passwordHash("not-used-for-join-test")
                .name("并发测试学生").role("STUDENT").build());
        userIds.add(user.getId());
        return user;
    }

    @FunctionalInterface
    private interface JoinTask {
        MessageResponse join(int index);
    }

    private record JoinOutcome(boolean success, HttpStatus status, String message) {}
}
