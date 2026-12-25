package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.ActivityResponse;
import com.campus.activity.dto.ApiDtos.AiRecommendationResponse;
import com.campus.activity.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiRecommendationServiceTest {
    private ActivityService activityService;

    @BeforeEach
    void setUp() {
        activityService = mock(ActivityService.class);
    }

    @Test
    void usesChatEcnuStructuredResultAndRejectsInventedActivityIds() {
        ActivityResponse photography = activity(2L, "校园摄影漫步", "社团", "用镜头记录校园建筑与湖区");
        ActivityResponse coding = activity(3L, "人工智能应用工作坊", "科技", "学习提示词和智能体");
        when(activityService.list(7L, null, null, "upcoming", "soon"))
                .thenReturn(List.of(photography, coding));
        AtomicReference<String> prompt = new AtomicReference<>();
        AtomicReference<ObjectNode> schema = new AtomicReference<>();
        ChatEcnuGateway gateway = new FakeGateway(true, """
                {"summary":"为你找到摄影和 AI 相关工作坊","recommendations":[
                  {"id":2,"score":94,"reason":"和校园摄影兴趣高度匹配"},
                  {"id":999,"score":99,"reason":"模型编造的活动"},
                  {"id":3,"score":78,"reason":"适合想把 AI 想法变成实践的学生"}
                ]}
                """, prompt, schema);
        AiRecommendationService service = new AiRecommendationService(activityService, gateway, new ObjectMapper());

        AiRecommendationResponse response = service.recommend(7L, "我喜欢摄影，也想尝试人工智能");

        assertEquals("CHATECNU", response.provider());
        assertEquals(List.of(2L, 3L), response.items().stream().map(item -> item.activity().id()).toList());
        assertEquals(94, response.items().get(0).score());
        assertTrue(prompt.get().contains("我喜欢摄影"));
        assertTrue(prompt.get().contains("校园摄影漫步"));
        assertTrue(schema.get().path("properties").has("recommendations"));
    }

    @Test
    void usesLocalKeywordRankingWhenChatEcnuIsNotConfigured() {
        ActivityResponse sports = activity(6L, "三人篮球挑战赛", "体育", "面向全校的篮球比赛");
        ActivityResponse photography = activity(2L, "校园摄影漫步", "社团", "沿校园建筑与湖区进行主题拍摄");
        when(activityService.list(8L, null, null, "upcoming", "soon"))
                .thenReturn(List.of(sports, photography));
        ChatEcnuGateway gateway = new FakeGateway(false, "", new AtomicReference<>(), new AtomicReference<>());
        AiRecommendationService service = new AiRecommendationService(activityService, gateway, new ObjectMapper());

        AiRecommendationResponse response = service.recommend(8L, "我最近喜欢摄影，想拍校园建筑");

        assertEquals("LOCAL", response.provider());
        assertEquals(2L, response.items().get(0).activity().id());
        assertTrue(response.items().get(0).reason().contains("摄影"), response.items().get(0).reason());
        assertTrue(response.notice().contains("尚未配置"));
    }

    @Test
    void fallsBackWhenAiReturnsMalformedOrNoUsableActivity() {
        when(activityService.list(9L, null, null, "upcoming", "soon"))
                .thenReturn(List.of(activity(2L, "校园摄影漫步", "社团", "主题拍摄")));
        ChatEcnuGateway gateway = new FakeGateway(true, "{\"recommendations\":[{\"id\":999}]}",
                new AtomicReference<>(), new AtomicReference<>());
        AiRecommendationService service = new AiRecommendationService(activityService, gateway, new ObjectMapper());

        AiRecommendationResponse response = service.recommend(9L, "想拍照");

        assertEquals("LOCAL", response.provider());
        assertEquals(2L, response.items().get(0).activity().id());
        assertTrue(response.notice().contains("未返回可用"));
    }

    @Test
    void fallsBackWhenAiAdapterThrowsAnUnexpectedRuntimeException() {
        when(activityService.list(12L, null, null, "upcoming", "soon"))
                .thenReturn(List.of(activity(2L, "校园摄影漫步", "社团", "主题拍摄")));
        ChatEcnuGateway gateway = new ChatEcnuGateway() {
            @Override public boolean isConfigured() { return true; }
            @Override public String completeJson(String systemPrompt, String userPrompt, ObjectNode schema) {
                throw new IllegalStateException("unexpected client failure");
            }
        };
        AiRecommendationService service = new AiRecommendationService(activityService, gateway, new ObjectMapper());

        AiRecommendationResponse response = service.recommend(12L, "想拍照");

        assertEquals("LOCAL", response.provider());
        assertEquals(2L, response.items().get(0).activity().id());
        assertTrue(response.notice().contains("暂时不可用"));
    }

    @Test
    void limitsEachStudentToSixRequestsPerMinute() {
        when(activityService.list(10L, null, null, "upcoming", "soon"))
                .thenReturn(List.of(activity(2L, "校园摄影漫步", "社团", "主题拍摄")));
        ChatEcnuGateway gateway = new FakeGateway(false, "", new AtomicReference<>(), new AtomicReference<>());
        AiRecommendationService service = new AiRecommendationService(activityService, gateway, new ObjectMapper());

        for (int i = 0; i < 6; i++) service.recommend(10L, "摄影");
        ApiException exception = assertThrows(ApiException.class, () -> service.recommend(10L, "摄影"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatus());
        assertTrue(exception.getMessage().contains("过于频繁"));
    }

    private ActivityResponse activity(long id, String title, String category, String description) {
        LocalDateTime start = LocalDateTime.now().plusDays(id);
        return new ActivityResponse(id, title, category, "全校", start, start.plusHours(2),
                "校园活动中心", "测试主办方", "https://example.com/a.jpg", description,
                100, 2, false, false, "upcoming", null, null);
    }

    private record FakeGateway(boolean configured, String response, AtomicReference<String> prompt,
                               AtomicReference<ObjectNode> schema) implements ChatEcnuGateway {
        @Override
        public boolean isConfigured() { return configured; }

        @Override
        public String completeJson(String systemPrompt, String userPrompt, ObjectNode responseSchema) {
            prompt.set(userPrompt);
            schema.set(responseSchema);
            return response;
        }
    }
}
