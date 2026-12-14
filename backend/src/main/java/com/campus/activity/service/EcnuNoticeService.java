package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.OfficialNoticeCandidate;
import com.campus.activity.exception.ApiException;
import com.campus.activity.repository.ActivityRepository;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service @RequiredArgsConstructor
public class EcnuNoticeService {
    private static final String NOTICES = "https://www.ecnu.edu.cn/tzgg.htm";
    private static final String LECTURES = "https://www.ecnu.edu.cn/wzcd/xsyj/xswh.htm";
    private static final Pattern TIME = Pattern.compile("(20\\d{2})-(\\d{1,2})-(\\d{1,2})\\s+(\\d{1,2}):(\\d{2})(?::(\\d{2}))?");
    private static final Pattern CHINESE_TIME = Pattern.compile("(?:活动时间|开始时间|放映时间|举办时间)[：:]\\s*(20\\d{2})年(\\d{1,2})月(\\d{1,2})日(?:（[^）]*）)?\\s*(\\d{1,2}):(\\d{2})");
    private final ActivityRepository activities;
    private volatile List<OfficialNoticeCandidate> cache = List.of();
    private volatile Instant cachedAt = Instant.EPOCH;

    public List<OfficialNoticeCandidate> preview() {
        if (cachedAt.isBefore(Instant.now().minusSeconds(900))) refresh();
        return cache.stream().map(c -> new OfficialNoticeCandidate(c.title(), c.sourceUrl(), c.sourceName(),
                c.category(), c.startTime(), c.location(), c.organizer(), c.description(), c.image(),
                activities.existsBySourceUrl(c.sourceUrl()))).toList();
    }

    private synchronized void refresh() {
        if (!cachedAt.isBefore(Instant.now().minusSeconds(900))) return;
        List<OfficialNoticeCandidate> found = new ArrayList<>();
        try { collect(NOTICES, ".tg-item a[href*=info/1183/]", "通知公告", "校园通知", found); }
        catch (IOException ignored) { /* The other official column may still be available. */ }
        try { collect(LECTURES, "a.m2xs_aBox[href*=info/1034/]", "学术文化", "学术", found); }
        catch (IOException ignored) { /* Keep the first column when this one is unavailable. */ }
        if (found.isEmpty()) throw new ApiException(HttpStatus.BAD_GATEWAY, "暂时无法读取华东师范大学官网，请稍后重试");
        cache = List.copyOf(found);
        cachedAt = Instant.now();
    }

    private void collect(String listUrl, String selector, String source, String category,
                         List<OfficialNoticeCandidate> found) throws IOException {
        Document list = fetch(listUrl);
        int count = 0;
        for (Element link : list.select(selector)) {
            if (count >= 4) break;
            String url = link.absUrl("href");
            if (!url.startsWith("https://www.ecnu.edu.cn/info/")) continue;
            String fallbackTitle = limit(link.text(), 120);
            if (source.equals("通知公告") && !looksLikeEvent(fallbackTitle)) continue;
            count++;
            String image = null;
            Element img = link.selectFirst("img[src]");
            if (img != null) image = limit(img.absUrl("src"), 500);
            try {
                Thread.sleep(350);
                found.add(readDetail(url, source, category, fallbackTitle, image));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (IOException e) {
                found.add(new OfficialNoticeCandidate(fallbackTitle, url, source, category,
                        null, null, "华东师范大学", "请打开官网原文核对活动内容。", image, false));
            }
        }
    }

    private OfficialNoticeCandidate readDetail(String url, String source, String category,
                                               String fallbackTitle, String image) throws IOException {
        Document page = fetch(url);
        Element heading = page.selectFirst(".m3ms_t");
        String title = limit(heading == null ? fallbackTitle : heading.text(), 120);
        Element body = page.selectFirst("#vsb_content, #vsb_content_1001");
        Element structured = page.selectFirst(".m3msEditor.m3jzEditor");
        String content = body == null ? "" : body.text();
        String start = structured == null ? null : field(structured, "开始时间");
        LocalDateTime date = parseTime(start);
        if (date == null) date = parseChineseTime(content);
        String location = structured == null ? null : field(structured, "举行地点");
        String organizer = structured == null ? null : field(structured, "主办单位");
        return new OfficialNoticeCandidate(title, url, source, category,
                date == null ? null : date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")),
                limit(location, 120), limit(organizer == null ? "华东师范大学" : organizer, 120),
                limit(content.isBlank() ? "请打开官网原文查看活动详情。" : content, 450), image, false);
    }

    private Document fetch(String url) throws IOException {
        return Jsoup.connect(url).userAgent("Mozilla/5.0 (compatible; CampusCourseProject/1.0)")
                .timeout(12000).maxBodySize(1024 * 1024).get();
    }

    private String field(Element element, String label) {
        Matcher matcher = Pattern.compile("<strong>\\s*" + Pattern.quote(label) + "[：:]\\s*</strong>\\s*([^<]+)")
                .matcher(element.html());
        return matcher.find() ? Jsoup.parse(matcher.group(1)).text().trim() : null;
    }

    private LocalDateTime parseTime(String text) {
        if (text == null) return null;
        Matcher m = TIME.matcher(text);
        if (!m.find()) return null;
        try { return LocalDateTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5))); }
        catch (RuntimeException e) { return null; }
    }

    private LocalDateTime parseChineseTime(String text) {
        Matcher m = CHINESE_TIME.matcher(text);
        if (!m.find()) return null;
        try { return LocalDateTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5))); }
        catch (RuntimeException e) { return null; }
    }

    private String limit(String value, int length) {
        return value == null ? null : value.substring(0, Math.min(value.length(), length));
    }

    private boolean looksLikeEvent(String title) {
        return List.of("活动", "讲座", "观影", "观看电影", "比赛", "征集", "论坛", "演出", "展览", "宣讲")
                .stream().anyMatch(title::contains);
    }
}
