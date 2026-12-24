package com.campus.activity.service;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

final class OfficialSourceUrlPolicy {
    private static final Pattern WECHAT_ARTICLE_PATH = Pattern.compile("^/s/[A-Za-z0-9_-]{8,}$");

    private OfficialSourceUrlPolicy() {}

    static boolean isOfficialEcnuUrl(String value) {
        URI uri = parse(value);
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) return false;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return host.equals("ecnu.edu.cn") || host.endsWith(".ecnu.edu.cn");
    }

    static boolean isLinkedWechatArticle(String value) {
        URI uri = parse(value);
        return uri != null
                && "https".equalsIgnoreCase(uri.getScheme())
                && "mp.weixin.qq.com".equalsIgnoreCase(uri.getHost())
                && uri.getPath() != null
                && WECHAT_ARTICLE_PATH.matcher(uri.getPath()).matches();
    }

    static boolean isAcceptedIntakeUrl(String value) {
        return isOfficialEcnuUrl(value) || isLinkedWechatArticle(value);
    }

    private static URI parse(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return URI.create(value.trim());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
