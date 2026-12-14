package com.campus.activity.service;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.exception.ApiException;
import com.campus.activity.model.User;
import com.campus.activity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder;
    private final SessionService sessions;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByUsername(req.username())) throw new ApiException(HttpStatus.CONFLICT, "用户名已存在");
        User user = users.save(User.builder().username(req.username()).passwordHash(encoder.encode(req.password()))
                .name(req.name()).college(req.college()).studentNo(req.studentNo()).build());
        return new AuthResponse(user.getId(), user.getUsername(), user.getName(), sessions.roleOf(user), sessions.issue(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = users.findByUsername(req.username())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        if (!encoder.matches(req.password(), user.getPasswordHash()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        return new AuthResponse(user.getId(), user.getUsername(), user.getName(), sessions.roleOf(user), sessions.issue(user));
    }

    @Transactional(readOnly = true)
    public ProfileResponse profile(Long id) { return toProfile(required(id)); }

    @Transactional
    public ProfileResponse update(Long id, ProfileUpdateRequest req) {
        User user = required(id);
        user.setName(req.name()); user.setCollege(req.college()); user.setStudentNo(req.studentNo());
        user.setEmail(req.email()); user.setPhone(req.phone()); user.setBio(req.bio());
        return toProfile(user);
    }

    public User required(Long id) {
        if (id == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "请先登录");
        return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "登录状态无效"));
    }

    private ProfileResponse toProfile(User u) {
        return new ProfileResponse(u.getId(),u.getUsername(),u.getName(),u.getCollege(),u.getStudentNo(),u.getEmail(),u.getPhone(),u.getBio());
    }
}
