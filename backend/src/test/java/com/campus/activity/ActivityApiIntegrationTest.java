package com.campus.activity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.LocalDateTime;

@SpringBootTest(properties = "app.chatecnu.api-key=") @AutoConfigureMockMvc @ActiveProfiles("test")
class ActivityApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Autowired com.campus.activity.repository.UserRepository scheduleUsers;
    @Autowired com.campus.activity.service.SessionService scheduleSessions;

    @Test void scheduleImportIsPrivateAndIdempotent() throws Exception {
        String auth = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andReturn().getResponse().getContentAsString();
        String token = "Bearer " + objectMapper.readTree(auth).get("token").asText();
        String url = "/api/me/schedule";
        String body = """
            {"items":[{"kind":"exam","title":"考试","startTime":"2027-01-11T10:30","endTime":"2027-01-11T12:30","seat":"66"}]}
            """;
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(post(url).header("Authorization",token).contentType(MediaType.APPLICATION_JSON)
                .content(body.replace("12:30","09:00"))).andExpect(status().isBadRequest());
        for (int n : new int[]{1,0})
            mvc.perform(post(url).header("Authorization",token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.added").value(n));
        String result = mvc.perform(get(url).header("Authorization",token))
                .andExpect(jsonPath("$[0].seat").value("66")).andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(result).get(0).get("id").asLong();
        var other = scheduleUsers.save(com.campus.activity.model.User.builder()
                .username("schedule-other").passwordHash("disabled").name("Other").build());
        String otherToken = "Bearer " + scheduleSessions.issue(other);
        mvc.perform(get(url).header("Authorization",otherToken)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(delete(url+"/"+id).header("Authorization",otherToken)).andExpect(status().isOk());
        mvc.perform(get(url).header("Authorization",token)).andExpect(jsonPath("$[0].id").value(id));
        scheduleUsers.delete(other);
        mvc.perform(delete(url+"/"+id).header("Authorization",token)).andExpect(status().isOk());
        mvc.perform(get(url).header("Authorization",token)).andExpect(jsonPath("$").isEmpty());
    }

    @Test void loginBrowseJoinAndUpdateProfile() throws Exception {
        String auth = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").isNumber())
                .andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(auth).get("userId").asLong();
        String token = objectMapper.readTree(auth).get("token").asText();
        mvc.perform(get("/api/users/me").header("X-User-Id",userId))
                .andExpect(status().is4xxClientError());

        String activities = mvc.perform(get("/api/activities").param("status","upcoming"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").exists())
                .andReturn().getResponse().getContentAsString();
        long activityId = objectMapper.readTree(activities).get(0).get("id").asLong();

        mvc.perform(post("/api/activities/{id}/join",activityId).header("Authorization","Bearer "+token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.message").value("报名成功"));
        mvc.perform(get("/api/me/activities").header("Authorization","Bearer "+token))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].joined").value(true));
        mvc.perform(put("/api/users/me").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"测试同学\",\"college\":\"计算机学院\",\"studentNo\":\"20260001\",\"email\":\"test@example.com\",\"phone\":\"13800000000\",\"bio\":\"测试资料\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("测试同学"));
    }

    @Test void adminCanManageActivitiesButStudentCannot() throws Exception {
        String student = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andReturn().getResponse().getContentAsString();
        String admin = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"aDMIN@123456\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String studentAuth = "Bearer " + objectMapper.readTree(student).get("token").asText();
        String adminAuth = "Bearer " + objectMapper.readTree(admin).get("token").asText();
        String start = LocalDateTime.now().plusDays(5).withNano(0).toString();
        String end = LocalDateTime.now().plusDays(5).plusHours(2).withNano(0).toString();
        var activityData = new java.util.HashMap<>(java.util.Map.of(
                "title","测试管理员活动", "category","科技", "college","全校",
                "startTime",start, "endTime",end, "location","测试楼", "organizer","管理员",
                "image","https://example.com/a.jpg", "description","用于权限测试", "capacity",20));
        activityData.put("campus", "临港");
        activityData.put("sourceUrl", "https://dase.ecnu.edu.cn/3f/12/c41469a802578/page.htm");
        String body = objectMapper.writeValueAsString(activityData);
        mvc.perform(post("/api/admin/activities").header("Authorization",studentAuth)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/activities").header("X-User-Id",2)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is4xxClientError());
        mvc.perform(post("/api/admin/activities").header("Authorization",adminAuth)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(get("/api/activities").param("keyword","测试管理员活动").param("campus","临港"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].campus").value("临港"));
        mvc.perform(get("/api/activities").param("keyword","测试管理员活动").param("campus","闵行"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        String list = mvc.perform(get("/api/admin/activities").header("Authorization",adminAuth))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = -1;
        for (var item : objectMapper.readTree(list)) {
            if ("测试管理员活动".equals(item.get("title").asText())) id = item.get("id").asLong();
        }
        if (id < 0) throw new AssertionError("创建的活动未出现在管理列表");
        mvc.perform(post("/api/activities/{id}/join",id).header("Authorization",studentAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("已加入个人计划；官网活动报名请查看原文"));
        mvc.perform(delete("/api/admin/activities/{id}",id).header("Authorization",adminAuth))
                .andExpect(status().isOk());
        mvc.perform(get("/api/activities/{id}",id)).andExpect(status().isNotFound());
        mvc.perform(post("/api/activities/{id}/join",1).header("Authorization",adminAuth))
                .andExpect(status().isForbidden());
    }

    @Test void studentCanRequestAiRecommendationAndUnauthenticatedUserCannot() throws Exception {
        String auth = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(auth).get("token").asText();

        mvc.perform(post("/api/ai/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preference\":\"我喜欢摄影和校园漫步\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ai/recommendations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preference\":\"我喜欢摄影和校园漫步\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("LOCAL"))
                .andExpect(jsonPath("$.items[0].activity.title").exists())
                .andExpect(jsonPath("$.items[0].reason").exists());
    }

    @Test void expiredTokenStillAllowsPublicActivitiesButNotPrivatePages() throws Exception {
        mvc.perform(get("/api/activities")
                        .header("Authorization", "Bearer expired-or-old-session-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mvc.perform(get("/api/me/activities")
                        .header("Authorization", "Bearer expired-or-old-session-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("登录已过期，请重新登录"));
    }

    @Test void onlyConfirmedParticipantsCanReviewEndedActivity() throws Exception {
        String studentLogin = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andReturn().getResponse().getContentAsString();
        String adminLogin = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"aDMIN@123456\"}"))
                .andReturn().getResponse().getContentAsString();
        long studentId = objectMapper.readTree(studentLogin).get("userId").asLong();
        String studentAuth = "Bearer " + objectMapper.readTree(studentLogin).get("token").asText();
        String adminAuth = "Bearer " + objectMapper.readTree(adminLogin).get("token").asText();
        var data = new java.util.HashMap<String,Object>();
        data.put("title", "评价权限测试活动"); data.put("category", "科技"); data.put("college", "全校");
        data.put("startTime", LocalDateTime.now().plusDays(2).withNano(0).toString());
        data.put("endTime", LocalDateTime.now().plusDays(2).plusHours(2).withNano(0).toString());
        data.put("location", "共青场篮球场"); data.put("organizer", "测试主办方");
        data.put("image", "https://example.com/a.jpg"); data.put("description", "用于评价流程测试"); data.put("capacity", 10);
        mvc.perform(post("/api/admin/activities").header("Authorization", adminAuth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(data))).andExpect(status().isOk());
        mvc.perform(get("/api/activities").param("keyword","评价权限测试活动").param("campus","普陀"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].campus").value("普陀"));
        mvc.perform(get("/api/activities").param("keyword","评价权限测试活动").param("campus","闵行"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        String list = mvc.perform(get("/api/admin/activities").header("Authorization", adminAuth))
                .andReturn().getResponse().getContentAsString();
        long activityId = -1;
        for (var item : objectMapper.readTree(list)) if ("评价权限测试活动".equals(item.get("title").asText())) activityId = item.get("id").asLong();
        if (activityId < 0) throw new AssertionError("测试活动未创建");
        mvc.perform(post("/api/activities/{id}/join", activityId).header("Authorization", studentAuth))
                .andExpect(status().isOk());
        mvc.perform(post("/api/activities/{id}/reviews", activityId).header("Authorization", studentAuth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5,\"comment\":\"组织很好\"}"))
                .andExpect(status().isBadRequest());
        data.put("startTime", LocalDateTime.now().minusDays(2).withNano(0).toString());
        data.put("endTime", LocalDateTime.now().minusDays(2).plusHours(2).withNano(0).toString());
        mvc.perform(put("/api/admin/activities/{id}", activityId).header("Authorization", adminAuth)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(data))).andExpect(status().isOk());
        mvc.perform(post("/api/activities/{id}/reviews", activityId).header("Authorization", studentAuth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5,\"comment\":\"组织很好\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/activities/{id}/participants/{userId}/completion", activityId, studentId)
                .header("Authorization", studentAuth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"completed\":true}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/activities/{id}/participants/{userId}/completion", activityId, studentId)
                .header("Authorization", adminAuth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"completed\":true}")).andExpect(status().isOk());
        mvc.perform(post("/api/activities/{id}/reviews", activityId).header("Authorization", studentAuth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5,\"comment\":\"组织很好\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/activities/{id}/reviews", activityId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.reviews[0].comment").value("组织很好"));
        mvc.perform(put("/api/admin/activities/{id}/participants/{userId}/completion", activityId, studentId)
                .header("Authorization", adminAuth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"completed\":false}")).andExpect(status().isConflict());
        mvc.perform(delete("/api/admin/activities/{id}", activityId).header("Authorization", adminAuth))
                .andExpect(status().isOk());
    }
}
