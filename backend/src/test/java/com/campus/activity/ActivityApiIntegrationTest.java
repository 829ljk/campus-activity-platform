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

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class ActivityApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test void loginBrowseJoinAndUpdateProfile() throws Exception {
        String auth = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"123456\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").isNumber())
                .andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(auth).get("userId").asLong();

        String activities = mvc.perform(get("/api/activities").param("status","upcoming"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").exists())
                .andReturn().getResponse().getContentAsString();
        long activityId = objectMapper.readTree(activities).get(0).get("id").asLong();

        mvc.perform(post("/api/activities/{id}/join",activityId).header("X-User-Id",userId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.message").value("报名成功"));
        mvc.perform(get("/api/me/activities").header("X-User-Id",userId))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].joined").value(true));
        mvc.perform(put("/api/users/me").header("X-User-Id",userId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"测试同学\",\"college\":\"计算机学院\",\"studentNo\":\"20260001\",\"email\":\"test@example.com\",\"phone\":\"13800000000\",\"bio\":\"测试资料\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("测试同学"));
    }
}
