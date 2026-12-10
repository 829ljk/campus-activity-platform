package com.campus.activity.controller;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/users") @RequiredArgsConstructor
public class UserController {
    private final UserService service;
    @GetMapping("/me") public ProfileResponse profile(@RequestHeader("X-User-Id") Long userId) { return service.profile(userId); }
    @PutMapping("/me") public ProfileResponse update(@RequestHeader("X-User-Id") Long userId,
                                                       @Valid @RequestBody ProfileUpdateRequest request) { return service.update(userId, request); }
}

