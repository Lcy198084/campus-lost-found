package com.lostfound.backend.controller;

import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.AuthDtos.LoginRequest;
import com.lostfound.backend.dto.AuthDtos.LoginResponse;
import com.lostfound.backend.dto.AuthDtos.RegisterRequest;
import com.lostfound.backend.dto.AuthDtos.UpdateProfileRequest;
import com.lostfound.backend.dto.AuthDtos.UserView;
import com.lostfound.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Result<UserView> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @GetMapping("/me")
    public Result<UserView> me() {
        return Result.ok(authService.me());
    }

    @PutMapping("/me")
    public Result<UserView> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok(authService.updateMe(request));
    }
}
