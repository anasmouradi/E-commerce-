package com.shopsphere.auth.controller;

import com.shopsphere.auth.dto.LoginRequest;
import com.shopsphere.auth.dto.LoginResponse;
import com.shopsphere.auth.dto.RegisterRequest;
import com.shopsphere.auth.dto.RegisterResponse;
import com.shopsphere.auth.service.AuthLoginService;
import com.shopsphere.auth.service.AuthRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.shopsphere.auth.dto.RefreshRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthRegistrationService registrationService;
    private final AuthLoginService loginService;

    public AuthController(
            AuthRegistrationService registrationService,
            AuthLoginService loginService
    ) {
        this.registrationService = registrationService;
        this.loginService = loginService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegisterResponse response = registrationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return ResponseEntity.ok(loginService.login(request));
    }
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @Valid @RequestBody RefreshRequest request
    ) {
        return ResponseEntity.ok(loginService.refresh(request.refreshToken()));
    }
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody RefreshRequest request
    ) {
        loginService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }
}