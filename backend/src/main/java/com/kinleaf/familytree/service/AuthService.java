package com.kinleaf.familytree.service;

import com.kinleaf.familytree.config.AppProperties;
import com.kinleaf.familytree.dto.AuthDtos;
import com.kinleaf.familytree.exception.ApiException;
import com.kinleaf.familytree.exception.BadRequestException;
import com.kinleaf.familytree.model.PasswordResetToken;
import com.kinleaf.familytree.model.RefreshToken;
import com.kinleaf.familytree.model.User;
import com.kinleaf.familytree.repository.PasswordResetTokenRepository;
import com.kinleaf.familytree.repository.RefreshTokenRepository;
import com.kinleaf.familytree.repository.UserRepository;
import com.kinleaf.familytree.security.CookieService;
import com.kinleaf.familytree.security.InputSanitizer;
import com.kinleaf.familytree.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);
    private static final Duration RESET_TOKEN_DURATION = Duration.ofMinutes(30);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CookieService cookieService;
    private final EmailService emailService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    // Dummy hash to equalize timing when email does not exist on login
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       CookieService cookieService,
                       EmailService emailService,
                       AuditService auditService,
                       AppProperties appProperties) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.emailService = emailService;
        this.auditService = auditService;
        this.appProperties = appProperties;
        this.dummyHash = passwordEncoder.encode("DummyTimingEqualizer#2026");
    }

    @Transactional
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest req,
                                          HttpServletRequest httpReq,
                                          HttpServletResponse httpRes) {
        String email = req.email().trim().toLowerCase();
        String fullName = InputSanitizer.cleanSingleLine(req.fullName(), 120);
        if (fullName == null || fullName.length() < 2) {
            throw new BadRequestException("Full name must be at least 2 characters.");
        }
        if (req.password().toLowerCase().contains(email.split("@")[0].toLowerCase())) {
            throw new BadRequestException("Password must not contain your email username.");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            // Non-enumerating error message
            throw new BadRequestException("Unable to complete registration with these details. Please sign in or reset your password.");
        }

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPreferredLanguage(InputSanitizer.normalizeLanguage(req.preferredLanguage()));
        user = userRepository.save(user);

        issueSessionCookies(user, httpReq, httpRes);
        auditService.log(null, user.getId(), user.getEmail(), "USER_REGISTERED", "USER",
                String.valueOf(user.getId()), "Account registered", httpReq);

        return toResponse(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.UserResponse login(AuthDtos.LoginRequest req,
                                       HttpServletRequest httpReq,
                                       HttpServletResponse httpRes) {
        String email = req.email().trim().toLowerCase();
        Optional<User> optUser = userRepository.findByEmailIgnoreCase(email);

        if (optUser.isEmpty()) {
            passwordEncoder.matches(req.password(), dummyHash);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        User user = optUser.get();
        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            auditService.log(null, user.getId(), user.getEmail(), "LOGIN_BLOCKED_LOCKED", "USER",
                    String.valueOf(user.getId()), "Attempt while account locked", httpReq);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Account temporarily locked due to repeated failed attempts. Please try again later.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(now.plus(LOCKOUT_DURATION));
                user.setFailedLoginAttempts(0);
                auditService.log(null, user.getId(), user.getEmail(), "ACCOUNT_LOCKED", "USER",
                        String.valueOf(user.getId()), "Locked after 5 failed login attempts", httpReq);
            } else {
                auditService.log(null, user.getId(), user.getEmail(), "LOGIN_FAILED", "USER",
                        String.valueOf(user.getId()), "Failed password attempt " + attempts, httpReq);
            }
            userRepository.save(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        issueSessionCookies(user, httpReq, httpRes);
        auditService.log(null, user.getId(), user.getEmail(), "LOGIN_SUCCESS", "USER",
                String.valueOf(user.getId()), "Signed in", httpReq);

        return toResponse(user);
    }

    @Transactional
    public AuthDtos.UserResponse refresh(HttpServletRequest httpReq, HttpServletResponse httpRes) {
        String rawRefresh = cookieService.extractCookie(httpReq, CookieService.REFRESH_COOKIE);
        if (rawRefresh == null || rawRefresh.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again.");
        }

        String hash = jwtService.sha256Hex(rawRefresh);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh session."));

        if (existing.isRevoked()) {
            // Possible token theft replay: revoke all sessions for this user
            refreshTokenRepository.revokeAllByUserId(existing.getUser().getId());
            cookieService.clearAuthCookies(httpReq, httpRes);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session invalidated for security. Please sign in again.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            cookieService.clearAuthCookies(httpReq, httpRes);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please sign in again.");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        User user = existing.getUser();
        issueSessionCookies(user, httpReq, httpRes);
        return toResponse(user);
    }

    @Transactional
    public void logout(HttpServletRequest httpReq, HttpServletResponse httpRes) {
        String rawRefresh = cookieService.extractCookie(httpReq, CookieService.REFRESH_COOKIE);
        if (rawRefresh != null && !rawRefresh.isBlank()) {
            String hash = jwtService.sha256Hex(rawRefresh);
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
        }
        cookieService.clearAuthCookies(httpReq, httpRes);
    }

    @Transactional
    public void requestPasswordReset(AuthDtos.ForgotPasswordRequest req, HttpServletRequest httpReq) {
        String email = req.email().trim().toLowerCase();
        Optional<User> optUser = userRepository.findByEmailIgnoreCase(email);
        if (optUser.isPresent()) {
            User user = optUser.get();
            passwordResetTokenRepository.invalidateAllByUserId(user.getId());

            String rawToken = jwtService.generateRandomOpaqueToken();
            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUser(user);
            resetToken.setTokenHash(jwtService.sha256Hex(rawToken));
            resetToken.setExpiresAt(Instant.now().plus(RESET_TOKEN_DURATION));
            passwordResetTokenRepository.save(resetToken);

            emailService.sendPasswordResetEmail(user.getEmail(), rawToken);
            auditService.log(null, user.getId(), user.getEmail(), "PASSWORD_RESET_REQUESTED", "USER",
                    String.valueOf(user.getId()), "Password reset token issued", httpReq);
        }
        // Always return identically whether email exists or not
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest req, HttpServletRequest httpReq) {
        String hash = jwtService.sha256Hex(req.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset link."));

        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired password reset link.");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
        refreshTokenRepository.revokeAllByUserId(user.getId());

        auditService.log(null, user.getId(), user.getEmail(), "PASSWORD_RESET_COMPLETED", "USER",
                String.valueOf(user.getId()), "Password reset completed", httpReq);
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
        return toResponse(user);
    }

    @Transactional
    public AuthDtos.UserResponse updatePreferences(Long userId, AuthDtos.UpdatePreferencesRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
        user.setPreferredLanguage(InputSanitizer.normalizeLanguage(req.preferredLanguage()));
        user = userRepository.save(user);
        return toResponse(user);
    }

    private void issueSessionCookies(User user, HttpServletRequest httpReq, HttpServletResponse httpRes) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String rawRefresh = jwtService.generateRandomOpaqueToken();

        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(jwtService.sha256Hex(rawRefresh));
        refreshEntity.setExpiresAt(Instant.now().plus(Duration.ofDays(appProperties.getRefreshTokenDays())));
        refreshTokenRepository.save(refreshEntity);

        cookieService.setAuthCookies(httpReq, httpRes, accessToken, rawRefresh);
    }

    private AuthDtos.UserResponse toResponse(User user) {
        return new AuthDtos.UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPreferredLanguage()
        );
    }
}
