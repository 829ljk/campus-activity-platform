package com.campus.activity.service;

import com.campus.activity.exception.ApiException;
import com.campus.activity.model.User;
import com.campus.activity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service @RequiredArgsConstructor
public class SessionService {
    private record Session(Long userId, Instant expiresAt) {}
    private final UserRepository users;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(user.getId(), Instant.now().plusSeconds(12 * 3600)));
        return token;
    }

    public User require(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer "))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "请先登录");
        String token = authorization.substring(7);
        Session session = sessions.get(token);
        if (session == null || session.expiresAt().isBefore(Instant.now())) {
            sessions.remove(token);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "登录已过期，请重新登录");
        }
        return users.findById(session.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "登录状态无效"));
    }

    public Long optionalId(String authorization) {
        if (authorization == null || authorization.isBlank()) return null;
        try {
            return require(authorization).getId();
        } catch (ApiException ignored) {
            // 公开活动接口遇到旧浏览器遗留的过期令牌时仍应按游客加载；
            // /api/me/** 和写操作继续通过 require/requireRole 返回 401。
            return null;
        }
    }

    public User requireRole(String authorization, String role) {
        User user = require(authorization);
        if (!role.equals(roleOf(user))) throw new ApiException(HttpStatus.FORBIDDEN, "当前身份无权执行此操作");
        return user;
    }

    public String roleOf(User user) {
        return user.getRole() == null ? "STUDENT" : user.getRole();
    }

    public void revoke(String authorization) {
        require(authorization);
        sessions.remove(authorization.substring(7));
    }
}
