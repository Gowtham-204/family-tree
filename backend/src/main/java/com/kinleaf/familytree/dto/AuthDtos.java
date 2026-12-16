package com.kinleaf.familytree.dto;

import com.kinleaf.familytree.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 254)
            String email,

            @NotBlank(message = "Password is required")
            @StrongPassword
            String password,

            @Size(max = 10)
            String preferredLanguage
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 254)
            String email,

            @NotBlank(message = "Password is required")
            @Size(max = 128)
            String password
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 254)
            String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "Reset token is required")
            @Size(min = 16, max = 128)
            String token,

            @NotBlank(message = "New password is required")
            @StrongPassword
            String newPassword
    ) {}

    public record UpdatePreferencesRequest(
            @NotBlank(message = "Language is required")
            @Size(min = 2, max = 10)
            String preferredLanguage
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            String preferredLanguage
    ) {}

    public record MessageResponse(String message) {}
}
