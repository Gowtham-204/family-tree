package com.kinleaf.familytree.controller;

import com.kinleaf.familytree.dto.AuthDtos;
import com.kinleaf.familytree.security.UserPrincipal;
import com.kinleaf.familytree.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }

    @GetMapping("/me")
    public AuthDtos.UserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.getCurrentUser(principal.getId());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.UserResponse> register(
            @Valid @RequestBody AuthDtos.RegisterRequest request,
            HttpServletRequest httpReq,
            HttpServletResponse httpRes) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request, httpReq, httpRes));
    }

    @PostMapping("/login")
    public AuthDtos.UserResponse login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest httpReq,
            HttpServletResponse httpRes) {
        return authService.login(request, httpReq, httpRes);
    }

    @PostMapping("/refresh")
    public AuthDtos.UserResponse refresh(HttpServletRequest httpReq, HttpServletResponse httpRes) {
        return authService.refresh(httpReq, httpRes);
    }

    @PostMapping("/logout")
    public AuthDtos.MessageResponse logout(HttpServletRequest httpReq, HttpServletResponse httpRes) {
        authService.logout(httpReq, httpRes);
        return new AuthDtos.MessageResponse("Signed out successfully.");
    }

    @PostMapping("/forgot-password")
    public AuthDtos.MessageResponse forgotPassword(
            @Valid @RequestBody AuthDtos.ForgotPasswordRequest request,
            HttpServletRequest httpReq) {
        authService.requestPasswordReset(request, httpReq);
        return new AuthDtos.MessageResponse(
                "If an account with that email exists, password reset instructions have been sent.");
    }

    @PostMapping("/reset-password")
    public AuthDtos.MessageResponse resetPassword(
            @Valid @RequestBody AuthDtos.ResetPasswordRequest request,
            HttpServletRequest httpReq) {
        authService.resetPassword(request, httpReq);
        return new AuthDtos.MessageResponse("Your password has been updated. Please sign in.");
    }

    @PatchMapping("/preferences")
    public AuthDtos.UserResponse updatePreferences(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AuthDtos.UpdatePreferencesRequest request) {
        return authService.updatePreferences(principal.getId(), request);
    }
}
