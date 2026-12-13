package com.campus.activity.controller;

import com.campus.activity.dto.ApiDtos.*;
import com.campus.activity.service.UserService;
import com.campus.activity.service.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/users") @RequiredArgsConstructor
public class UserController {
    private final UserService service;
    private final SessionService sessions;
    @GetMapping("/me") public ProfileResponse profile(@RequestHeader("Authorization") String authorization) {
        return service.profile(sessions.require(authorization).getId());
    }
    @PutMapping("/me") public ProfileResponse update(@RequestHeader("Authorization") String authorization,
                                                       @Valid @RequestBody ProfileUpdateRequest request) {
        return service.update(sessions.require(authorization).getId(), request);
    }
}

