package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.OfficialNoticeCandidate;
import com.campus.activity.exception.ApiException;
import com.campus.activity.repository.ActivityRepository;
import lombok.RequiredArgsConstructor;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class EcnuNoticeService {
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private static final int CACHE_SECONDS = 900;
    private static final int UNKNOWN_DATE_CANDIDATE_DAYS = 7;
    private static final String USER_AGENT = "Mozilla/5.0 (compatible; ECNU Campus Activity Preview/2.0)";
    private static final DateTimeFormatter API_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private static final Pattern FULL_DATE = Pattern.compile("(20\\d{2})\\s*[-/.年]\\s*(\\d{1,2})\\s*[-/.月]\\s*(\\d{1,2})");
    private static final Pattern MONTH_DAY_YEAR = Pattern.compile("(\\d{1,2})-(\\d{1,2})\\s*(20\\d{2})");
    private static final Pattern TITLE_DATE = Pattern.compile("(?:(20\\d{2})\\s*年\\s*)?(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");
    private static final Pattern DATE_TIME = Pattern.compile(
            "(20\\d{2})\\s*[年./-]\\s*(\\d{1,2})\\s*[月./-]\\s*(\\d{1,2})\\s*日?.*?"
                    + "(上午|下午|晚上|中午)?\\s*(\\d{1,2})\\s*[:：]\\s*(\\d{2})");
    private static final List<String> START_LABELS = List.of(
            "开始时间", "活动时间", "举办时间", "报告时间", "讲座时间", "论坛时间", "会议时间", "放映时间", "时间");
    private static final List<String> LOCATION_LABELS = List.of(
            "举行地点", "活动地点", "举办地点", "报告地点", "讲座地点", "论坛地点", "会议地点", "地点");
    private static final List<String> ORGANIZER_LABELS = List.of(
            "主办单位", "主办方", "举办单位", "承办单位", "组织单位");

    private static final List<String> EVENT_KEYWORDS = List.of(
            "活动", "讲座", "报告", "讲坛", "论坛", "沙龙", "巡讲", "预告", "观影", "观看电影",
            "放映", "比赛", "大赛", "竞赛", "挑战赛", "征集", "招募", "演出", "展览", "宣讲",
            "交流会", "分享会", "训练营", "开放日", "工作坊", "读书会", "音乐会", "运动会",
            "嘉年华", "招聘会", "参观", "培训", "研讨", "对话会");
    private static final Pattern ADMIN_NOTICE = Pattern.compile(
            "回顾|公示|名单|入选结果|评审结果|年鉴|撰稿|信访|工作总结|工作报告|招标|采购|停课|调课|"
                    + "考试安排|成绩|费用|报销|须知|审批程序|管理办法|实施细则|管理办法|申报指南|招生简章");

    private static final List<OfficialSource> SOURCES = List.of(
            new OfficialSource("https://www.ecnu.edu.cn/tzgg.htm", ".tg-item a[href]",
                    "主站 · 通知公告", "校园通知", "华东师范大学", 6, true, false, true),
            new OfficialSource("https://www.ecnu.edu.cn/wzcd/xsyj/xswh.htm", "a.m2xs_aBox[href]",
                    "主站 · 学术文化", "学术", "华东师范大学", 10, false, false, true),
            new OfficialSource("https://yjsy.ecnu.edu.cn/tzggwxsw/list.htm", ".jzlb .btt3 a[href]",
                    "研究生院 · 学生通知", "学术", "研究生院", 6, true, false, true),
            new OfficialSource("https://dase.ecnu.edu.cn/xsbg/list.htm", ".news_title a[href]",
                    "数据科学学院 · 学术报告", "学术", "数据科学与工程学院", 8, false, false, true),
            new OfficialSource("https://sem.ecnu.edu.cn/ltwjz/list.htm", ".jzlb .btt3 a[href]",
                    "经管学院 · 论坛讲座", "学术", "经济与管理学院", 8, false, false, true),
            new OfficialSource("https://sees.ecnu.edu.cn/41128/list.htm", ".news_title a[href]",
                    "生环学院 · 学术报告", "学术", "生态与环境科学学院", 8, false, false, true),
            new OfficialSource("https://law.ecnu.edu.cn/main.htm", "a.btt-5[href*=mp.weixin.qq.com]",
                    "法学院 · 学术动态", "学术", "法学院", 5, false, true, false),
            new OfficialSource("https://xsgzb.ecnu.edu.cn/gg1/list.psp", "li.news a[href]",
                    "学生工作部 · 通知公告", "校园通知", "学生工作部", 6, true, false, true));

    private final ActivityRepository activities;
    private volatile List<OfficialNoticeCandidate> cache = List.of();
    private volatile Instant cachedAt = Instant.EPOCH;

    public List<OfficialNoticeCandidate> preview() {
        if (cachedAt.isBefore(Instant.now().minusSeconds(CACHE_SECONDS))) refresh();
        return cache.stream()
                .map(candidate -> new OfficialNoticeCandidate(
                        candidate.title(), candidate.sourceUrl(), candidate.sourceName(), candidate.category(),
                        candidate.startTime(), candidate.location(), candidate.organizer(), candidate.description(),
                        candidate.image(), activities.existsBySourceUrl(candidate.sourceUrl())))
                .toList();
    }

    private synchronized void refresh() {
        if (!cachedAt.isBefore(Instant.now().minusSeconds(CACHE_SECONDS))) return;
        ExecutorService executor = Executors.newFixedThreadPool(Math.min(4, SOURCES.size()));
        try {
            List<CompletableFuture<SourceResult>> jobs = SOURCES.stream()
                    .map(source -> CompletableFuture.supplyAsync(() -> collect(source), executor))
                    .toList();
            List<OfficialNoticeCandidate> all = new ArrayList<>();
            boolean anySourceAvailable = false;
            for (CompletableFuture<SourceResult> job : jobs) {
                SourceResult result = job.join();
                anySourceAvailable = anySourceAvailable || result.available();
                all.addAll(result.candidates());
            }
            if (!anySourceAvailable) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "暂时无法读取华东师范大学官方栏目，请稍后重试");
            }
            cache = List.copyOf(dedupeAndSort(all));
            cachedAt = Instant.now();
        } finally {
            executor.shutdownNow();
        }
    }

    private SourceResult collect(OfficialSource source) {
        Document list;
        try {
            list = fetch(source.listUrl());
        } catch (IOException | RuntimeException ignored) {
            return new SourceResult(List.of(), false);
        }

        List<OfficialNoticeCandidate> candidates = new ArrayList<>();
        LocalDate today = LocalDate.now(SHANGHAI);
        for (Element link : list.select(source.selector())) {
            if (candidates.size() >= source.maxItems()) break;
            String url = link.absUrl("href");
            boolean allowed = source.allowLinkedWechat()
                    ? OfficialSourceUrlPolicy.isAcceptedIntakeUrl(url)
                    : OfficialSourceUrlPolicy.isOfficialEcnuUrl(url);
            if (!allowed) continue;

            String title = cleanTitle(listTitle(link));
            if (title.isBlank() || ADMIN_NOTICE.matcher(title).find()) continue;
            if (source.requireEventKeyword() && !looksLikeEvent(title)) continue;

            LocalDate publishedAt = publishedDate(link);
            String image = listImage(link);
            OfficialNoticeCandidate candidate = fallbackCandidate(source, url, title, image);
            if (source.fetchDetail()) {
                try {
                    Thread.sleep(120);
                    candidate = parseDetail(fetch(url), source, url, title, image, publishedAt);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (IOException | RuntimeException ignored) {
                    // The official list entry remains useful for administrators to review.
                }
            }
            if (isStillRelevant(candidate, publishedAt, today)) candidates.add(candidate);
        }
        return new SourceResult(List.copyOf(candidates), true);
    }

    OfficialNoticeCandidate parseDetail(Document page, OfficialSource source, String url, String fallbackTitle,
                                        String listImage, LocalDate publishedAt) {
        if (isLoginOrChallengePage(page)) {
            return fallbackCandidate(source, url, fallbackTitle, listImage);
        }

        Element heading = page.selectFirst(".m3ms_t, h1.arti_title, .article h1, h1");
        String title = cleanTitle(heading == null || heading.text().isBlank() ? fallbackTitle : heading.text());
        if (title.isBlank()) title = fallbackTitle;

        List<Element> fieldAreas = articleFieldAreas(page);
        Element content = contentElement(page);
        String startText = extractField(fieldAreas, START_LABELS);
        LocalDateTime start = parseDateTime(startText);
        if (start == null && startText == null && content != null) start = parseDateTime(content.text());

        String location = extractField(fieldAreas, LOCATION_LABELS);
        String organizer = extractField(fieldAreas, ORGANIZER_LABELS);
        String body = content == null ? "" : cleanText(content.text());
        String image = content == null ? null : contentImage(content);
        if (image == null) image = listImage;

        return new OfficialNoticeCandidate(
                limit(title, 120), url, source.sourceName(), resolveCategory(source, title),
                start == null ? null : start.format(API_TIME),
                limit(location, 120),
                limit(organizer == null || organizer.isBlank() ? source.organizer() : organizer, 120),
                limit(body.isBlank() ? "请打开官方原文核对活动内容。" : body, 450),
                limit(image, 500), false);
    }

    boolean isStillRelevant(OfficialNoticeCandidate candidate, LocalDate publishedAt, LocalDate today) {
        LocalDate eventDate = eventDate(candidate, publishedAt == null ? today : publishedAt);
        if (eventDate != null) return !eventDate.isBefore(today);
        return publishedAt == null || !publishedAt.isBefore(today.minusDays(UNKNOWN_DATE_CANDIDATE_DAYS));
    }

    List<OfficialNoticeCandidate> dedupeAndSort(List<OfficialNoticeCandidate> candidates) {
        Map<String, OfficialNoticeCandidate> unique = new LinkedHashMap<>();
        for (OfficialNoticeCandidate candidate : candidates) {
            String key = normalizeTitle(candidate.title());
            if (key.isBlank()) key = candidate.sourceUrl();
            unique.merge(key, candidate, (existing, incoming) -> richerCandidate(existing, incoming));
        }
        return unique.values().stream()
                .sorted(Comparator.comparing(OfficialNoticeCandidate::startTime,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private Document fetch(String url) throws IOException {
        Connection.Response response = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .timeout(10_000)
                .maxBodySize(1024 * 1024)
                .followRedirects(true)
                .execute();
        if (!OfficialSourceUrlPolicy.isOfficialEcnuUrl(response.url().toString())) {
            throw new IOException("官方页面跳转到了非华东师大域名");
        }
        return response.parse();
    }

    private OfficialNoticeCandidate fallbackCandidate(OfficialSource source, String url, String title, String image) {
        return new OfficialNoticeCandidate(limit(title, 120), url, source.sourceName(),
                resolveCategory(source, title), null, null, source.organizer(),
                "请打开官方原文核对活动时间、地点和报名方式。", limit(image, 500), false);
    }

    private String extractField(List<Element> areas, List<String> labels) {
        for (Element area : areas) {
            for (String label : labels) {
                Pattern pattern = fieldPattern(label);
                Pattern exact = exactLabelPattern(label);
                for (Element element : area.select("p, li, tr, strong, h1, h2, h3, h4")) {
                    String text = cleanText(element.text());
                    Matcher field = pattern.matcher(text);
                    if (field.find() && !field.group(1).isBlank()) return limit(field.group(1).trim(), 180);
                    if (exact.matcher(text).matches()) {
                        Element sibling = element.nextElementSibling();
                        if (sibling != null && !sibling.text().isBlank()) return limit(cleanText(sibling.text()), 180);
                    }
                }
                for (Element row : area.select("tr")) {
                    List<Element> cells = row.children();
                    for (int i = 0; i < cells.size() - 1; i++) {
                        if (exactLabelPattern(label).matcher(cleanText(cells.get(i).text())).matches()
                                && !cells.get(i + 1).text().isBlank()) {
                            return limit(cleanText(cells.get(i + 1).text()), 180);
                        }
                    }
                }
            }
        }
        return null;
    }

    LocalDateTime parseDateTime(String text) {
        if (text == null || text.isBlank()) return null;
        Matcher matcher = DATE_TIME.matcher(cleanText(text));
        if (!matcher.find()) return null;
        try {
            int hour = Integer.parseInt(matcher.group(5));
            String period = matcher.group(4);
            if (("下午".equals(period) || "晚上".equals(period)) && hour < 12) hour += 12;
            if ("中午".equals(period) && hour < 11) hour += 12;
            if ("上午".equals(period) && hour == 12) hour = 0;
            return LocalDateTime.of(
                    Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3)), hour, Integer.parseInt(matcher.group(6)));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private LocalDate eventDate(OfficialNoticeCandidate candidate, LocalDate reference) {
        if (candidate.startTime() != null) {
            try {
                return LocalDateTime.parse(candidate.startTime(), API_TIME).toLocalDate();
            } catch (RuntimeException ignored) {
                // Fall through to a date written in the title.
            }
        }
        Matcher matcher = TITLE_DATE.matcher(candidate.title());
        if (!matcher.find()) return null;
        int year = matcher.group(1) == null ? reference.getYear() : Integer.parseInt(matcher.group(1));
        try {
            LocalDate date = LocalDate.of(year, Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)));
            if (matcher.group(1) == null && date.isBefore(reference.minusDays(30))) date = date.plusYears(1);
            return date;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    LocalDate publishedDate(Element link) {
        LocalDate linkDate = publishedDate(link.text());
        if (linkDate != null) return linkDate;
        Element item = link.closest(".tg-item, .jzlb, li.news, li, article");
        if (item == null) item = link.parent();
        if (item == null) return null;
        return publishedDate(item.text());
    }

    private LocalDate publishedDate(String value) {
        String text = cleanText(value);
        Matcher full = FULL_DATE.matcher(text);
        if (full.find()) return safeDate(full.group(1), full.group(2), full.group(3));
        Matcher compact = MONTH_DAY_YEAR.matcher(text);
        return compact.find() ? safeDate(compact.group(3), compact.group(1), compact.group(2)) : null;
    }

    private LocalDate safeDate(String year, String month, String day) {
        try {
            return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private List<Element> articleFieldAreas(Document page) {
        List<Element> areas = new ArrayList<>();
        addIfPresent(areas, page.selectFirst("#vsb_content, #vsb_content_1001"));
        addIfPresent(areas, page.selectFirst(".m3msEditor.m3jzEditor"));
        addIfPresent(areas, page.selectFirst(".wp_articlecontent"));
        addIfPresent(areas, page.selectFirst(".article .read"));
        return areas;
    }

    private Element contentElement(Document page) {
        Element firstPresent = null;
        for (String selector : List.of("#vsb_content, #vsb_content_1001", ".m3msEditor.m3jzEditor",
                ".wp_articlecontent", ".article .read")) {
            Element element = page.selectFirst(selector);
            if (element == null) continue;
            if (firstPresent == null) firstPresent = element;
            if (!element.text().isBlank()) return element;
        }
        return firstPresent;
    }

    private String contentImage(Element content) {
        Element image = content.selectFirst("img[src]");
        return image == null ? null : image.absUrl("src");
    }

    private String listTitle(Element link) {
        Element heading = link.selectFirst(".btt-6, .news_title");
        if (heading != null && !heading.text().isBlank()) return heading.text();
        return link.hasAttr("title") && !link.attr("title").isBlank() ? link.attr("title") : link.text();
    }

    private String listImage(Element link) {
        Element image = link.selectFirst("img[src]");
        if (image != null) return image.absUrl("src");
        Element parent = link.closest(".tg-item, .jzlb, li.news, li, article");
        image = parent == null ? null : parent.selectFirst("img[src]");
        return image == null ? null : image.absUrl("src");
    }

    private boolean isLoginOrChallengePage(Document page) {
        String title = page.title();
        return title.contains("统一身份认证") || title.contains("登录")
                || page.selectFirst("#casLoginForm, .weui-msg__title") != null;
    }

    private boolean looksLikeEvent(String title) {
        return EVENT_KEYWORDS.stream().anyMatch(title::contains);
    }

    private String resolveCategory(OfficialSource source, String title) {
        if ("研究生院 · 学生通知".equals(source.sourceName())
                && List.of("国际", "留学", "公派", "交流", "宣讲").stream().anyMatch(title::contains)) {
            return "交流";
        }
        return source.category();
    }

    private OfficialNoticeCandidate richerCandidate(OfficialNoticeCandidate first,
                                                     OfficialNoticeCandidate second) {
        return candidateScore(second) > candidateScore(first) ? second : first;
    }

    private int candidateScore(OfficialNoticeCandidate candidate) {
        int score = 0;
        if (candidate.startTime() != null) score += 8;
        if (candidate.location() != null && !candidate.location().isBlank()) score += 4;
        if (candidate.image() != null && !candidate.image().isBlank()) score += 2;
        if (candidate.description() != null && !candidate.description().startsWith("请打开")) score += 2;
        return score;
    }

    private Pattern fieldPattern(String label) {
        String spaced = label.codePoints().mapToObj(Character::toString)
                .map(Pattern::quote).collect(Collectors.joining("\\s*"));
        return Pattern.compile("^\\s*" + spaced + "\\s*[：:]\\s*(.+)$");
    }

    private Pattern exactLabelPattern(String label) {
        String spaced = label.codePoints().mapToObj(Character::toString)
                .map(Pattern::quote).collect(Collectors.joining("\\s*"));
        return Pattern.compile("^\\s*" + spaced + "\\s*$");
    }

    private String normalizeTitle(String title) {
        return title == null ? "" : title.toLowerCase(Locale.ROOT)
                .replaceAll("[\\s·：:丨|｜—\\-《》“”\\\"'（）()【】\\[\\]]+", "");
    }

    private String cleanTitle(String value) {
        return cleanText(value).replaceFirst("^【[^】]+】\\s*", "");
    }

    private String cleanText(String value) {
        return value == null ? "" : value.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    }

    private String limit(String value, int length) {
        return value == null || value.isBlank() ? null : value.substring(0, Math.min(value.length(), length));
    }

    private void addIfPresent(List<Element> elements, Element element) {
        if (element != null && elements.stream().noneMatch(existing -> existing == element)) elements.add(element);
    }

    record OfficialSource(String listUrl, String selector, String sourceName, String category,
                          String organizer, int maxItems, boolean requireEventKeyword,
                          boolean allowLinkedWechat, boolean fetchDetail) {
    }

    private record SourceResult(List<OfficialNoticeCandidate> candidates, boolean available) {}
}
