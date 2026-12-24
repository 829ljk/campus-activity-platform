package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.OfficialNoticeCandidate;
import com.campus.activity.repository.ActivityRepository;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class EcnuNoticeServiceTest {
    private final EcnuNoticeService service = new EcnuNoticeService(mock(ActivityRepository.class));
    private final EcnuNoticeService.OfficialSource source = new EcnuNoticeService.OfficialSource(
            "https://sem.ecnu.edu.cn/ltwjz/list.htm", ".jzlb a", "经管学院 · 论坛讲座",
            "学术", "经济与管理学院", 8, false, false, true);

    @Test
    void parsesLectureTimeLocationAndOrganizerFromDepartmentPage() {
        String url = "https://sem.ecnu.edu.cn/38/3d/c42846a800829/page.htm";
        String html = """
                <html><head><title>经管双周论坛第51期</title></head><body>
                  <h1 class="arti_title">经管双周论坛第51期（12月5日）丨张乐：可信学习</h1>
                  <div class="wp_articlecontent">
                    <p><strong>时 间：</strong><span>2026年12月15日（周二）下午15：00-17：30</span></p>
                    <p><strong>地 点：</strong><span>理科大楼A1114会议室</span></p>
                    <p><strong>主办单位：</strong><span>经济与管理学院</span></p>
                    <p>内容简介：本场讲座讨论教育投资中的同伴效应。</p>
                  </div>
                </body></html>
                """;

        OfficialNoticeCandidate candidate = service.parseDetail(
                Jsoup.parse(html, url), source, url, "备用标题", null, LocalDate.of(2026, 12, 14));

        assertEquals("2026-12-15T15:00", candidate.startTime());
        assertEquals("理科大楼A1114会议室", candidate.location());
        assertEquals("经济与管理学院", candidate.organizer());
        assertEquals("经管学院 · 论坛讲座", candidate.sourceName());
        assertTrue(candidate.description().contains("同伴效应"));
    }

    @Test
    void keepsListMetadataWhenOfficialDetailRequiresLogin() {
        String url = "https://yjsy.ecnu.edu.cn/3d/12/c3610a802066/page.htm";
        String html = """
                <html><head><title>统一身份认证平台</title></head><body>
                  <form id="casLoginForm"><input name="username"></form>
                </body></html>
                """;
        EcnuNoticeService.OfficialSource graduateSource = new EcnuNoticeService.OfficialSource(
                "https://yjsy.ecnu.edu.cn/tzggwxsw/list.htm", ".jzlb a", "研究生院 · 学生通知",
                "学术", "研究生院", 6, true, false, true);

        OfficialNoticeCandidate candidate = service.parseDetail(Jsoup.parse(html, url), graduateSource, url,
                "国际交流｜关于参加2027年国家公派政策宣讲会暨国家公派留学经验交流会的通知", null, null);

        assertEquals("国际交流｜关于参加2027年国家公派政策宣讲会暨国家公派留学经验交流会的通知", candidate.title());
        assertNull(candidate.startTime());
        assertEquals("研究生院", candidate.organizer());
    }

    @Test
    void filtersPastKnownEventsAndStaleUnknownCandidates() {
        LocalDate today = LocalDate.of(2026, 12, 24);
        assertTrue(service.isStillRelevant(candidate("明天的活动", "2026-12-25T14:00"), null, today));
        assertFalse(service.isStillRelevant(candidate("昨天的活动", "2026-12-23T14:00"), null, today));
        assertFalse(service.isStillRelevant(candidate("12月20日学术报告", null), LocalDate.of(2026, 12, 20), today));
        assertTrue(service.isStillRelevant(candidate("待核对活动", null), LocalDate.of(2026, 12, 23), today));
        assertFalse(service.isStillRelevant(candidate("过期待核对活动", null), LocalDate.of(2026, 12, 10), today));
    }

    @Test
    void deduplicatesByTitleAndKeepsRicherCandidate() {
        OfficialNoticeCandidate sparse = new OfficialNoticeCandidate(
                "同一场讲座", "https://sem.ecnu.edu.cn/a", "经管学院 · 论坛讲座", "学术",
                null, null, "经济与管理学院", "请打开官方原文核对活动内容。", null, false);
        OfficialNoticeCandidate rich = new OfficialNoticeCandidate(
                "同一场讲座", "https://dase.ecnu.edu.cn/b", "数据科学学院 · 学术报告", "学术",
                "2026-12-25T14:00", "理科大楼", "数据科学与工程学院", "完整介绍", null, false);

        List<OfficialNoticeCandidate> result = service.dedupeAndSort(List.of(sparse, rich));

        assertEquals(1, result.size());
        assertEquals("https://dase.ecnu.edu.cn/b", result.get(0).sourceUrl());
        assertEquals("2026-12-25T14:00", result.get(0).startTime());
    }

    @Test
    void sourceUrlPolicyOnlyAcceptsOfficialSitesAndLinkedWechatArticles() {
        assertTrue(OfficialSourceUrlPolicy.isAcceptedIntakeUrl(
                "https://dase.ecnu.edu.cn/3f/12/c41469a802578/page.htm"));
        assertTrue(OfficialSourceUrlPolicy.isAcceptedIntakeUrl(
                "https://mp.weixin.qq.com/s/O_jTZm4SWP1iDK-pK9pEOw"));
        assertFalse(OfficialSourceUrlPolicy.isAcceptedIntakeUrl(
                "https://ecnu.edu.cn.example.org/activity"));
        assertFalse(OfficialSourceUrlPolicy.isAcceptedIntakeUrl(
                "https://mp.weixin.qq.com/not-an-article"));
        assertFalse(OfficialSourceUrlPolicy.isAcceptedIntakeUrl("http://www.ecnu.edu.cn/info/1034/1.htm"));
    }

    @Test
    void readsPublicationDateFromEachItemInsideASharedContainer() {
        String html = """
                <div class="nrk-1">
                  <a class="btt-5" href="https://mp.weixin.qq.com/s/O_jTZm4SWP1iDK-pK9pEOw">
                    <div class="time-2">2026-12-24</div><div class="btt-6">今天的预告</div>
                  </a>
                  <a class="btt-5" href="https://mp.weixin.qq.com/s/YkqpnBvyjBtou2bJWhCrew">
                    <div class="time-2">2026-12-23</div><div class="btt-6">昨天的预告</div>
                  </a>
                </div>
                """;
        var links = Jsoup.parse(html).select("a.btt-5");

        assertEquals(LocalDate.of(2026, 12, 24), service.publishedDate(links.get(0)));
        assertEquals(LocalDate.of(2026, 12, 23), service.publishedDate(links.get(1)));
    }

    private OfficialNoticeCandidate candidate(String title, String startTime) {
        return new OfficialNoticeCandidate(title, "https://www.ecnu.edu.cn/info/1034/1.htm",
                "测试来源", "学术", startTime, null, "华东师范大学", "测试", null, false);
    }
}
