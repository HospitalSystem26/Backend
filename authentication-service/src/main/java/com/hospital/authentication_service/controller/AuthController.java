package com.hospital.authentication_service.controller;

import com.hospital.authentication_service.dto.*;
import com.hospital.authentication_service.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /auth/register
     * Open self-registration — restricted to role=PATIENT only.
     * Staff accounts must be created by an ADMIN via POST /auth/register-staff.
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("POST /auth/register — email={}", request.email());
        authService.registerPatient(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("message",
                        "Registration successful. Please check your email to verify your account."));
    }

    /**
     * POST /auth/register-staff
     * Admin-only endpoint to create staff accounts with any role
     * (ADMIN, DOCTOR, NURSE, RECEPTIONIST, LAB_TECHNICIAN).
     * Requires a valid JWT with role=ADMIN.
     */
    @PostMapping("/register-staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> registerStaff(@Valid @RequestBody RegisterRequest request) {
        log.info("POST /auth/register-staff — email={}, role={}", request.email(), request.role());
        authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("message",
                        "Staff account created successfully. A verification email has been sent."));
    }

    /**
     * POST /auth/bootstrap-admin
     * One-time endpoint to create an ADMIN on a fresh database.
     */
    @PostMapping("/bootstrap-admin")
    public ResponseEntity<Map<String, String>> bootstrapAdmin(@Valid @RequestBody RegisterRequest request) {
        log.info("POST /auth/bootstrap-admin — email={}", request.email());
        authService.bootstrapAdmin(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("message",
                        "Bootstrap successful. First ADMIN account created. A verification email has been sent."));
    }

    /**
     * POST /auth/verify-otp
     * Verifies a 6-digit OTP sent to the user's email during registration.
     * Body: { "email": "user@example.com", "otp": "483920" }
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, String>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        log.info("POST /auth/verify-otp — email={}", request.email());
        authService.verifyOtp(request.email(), request.otp());
        return ResponseEntity.ok(Map.of("message", "Email verified successfully. You may now log in."));
    }

    /**
     * POST /auth/resend-otp
     * Generates and sends a new OTP, invalidating the previous one.
     * Body: { "email": "user@example.com" }
     */
    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, String>> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        log.info("POST /auth/resend-otp — email={}", request.email());
        authService.resendOtp(request.email());
        return ResponseEntity.ok(Map.of("message", "A new verification code has been sent to your email."));
    }

    /**
     * POST /auth/login
     * Authenticates a verified user and returns JWT access + refresh tokens.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("POST /auth/login — email={}", request.email());
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * POST /auth/refresh
     * Exchanges a valid refresh token for a new access token.
     */
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        log.info("POST /auth/refresh");
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(response);
    }

    /**
     * POST /auth/forgot-password
     * Initiates password reset — generates a 6-digit OTP and sends it to the registered email.
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        log.info("POST /auth/forgot-password — email={}", request.email());
        authService.forgotPassword(request);
        return ResponseEntity.ok(Map.of("message",
                "If an account with that email exists, a password reset code has been sent."));
    }

    /**
     * POST /auth/reset-password
     * Resets the password using { email, otp, newPassword }.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        log.info("POST /auth/reset-password — email={}", request.email());
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Password has been reset successfully. You may now log in."));
    }

    /**
     * POST /auth/resend-password-reset-otp
     * Generates and sends a new password-reset OTP, invalidating the previous one.
     */
    @PostMapping("/resend-password-reset-otp")
    public ResponseEntity<Map<String, String>> resendPasswordResetOtp(@Valid @RequestBody ResendPasswordResetOtpRequest request) {
        log.info("POST /auth/resend-password-reset-otp — email={}", request.email());
        authService.resendPasswordResetOtp(request.email());
        return ResponseEntity.ok(Map.of("message", "A new password reset code has been sent to your email."));
    }

    /**
     * GET /auth/me
     * Returns the current authenticated user's profile (protected endpoint).
     * The principal is the email address set by JwtAuthenticationFilter.
     */
    @GetMapping("/me")
    public ResponseEntity<UserInfoResponse> getCurrentUser(@AuthenticationPrincipal String email) {
        log.info("GET /auth/me — email={}", email);
        UserInfoResponse userInfo = authService.getCurrentUser(email);
        return ResponseEntity.ok(userInfo);
    }

    /**
     * GET /auth/users
     * Returns all registered users (Admin only).
     * Uses UserSummaryDTO to avoid exposing sensitive fields.
     */
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<java.util.List<UserSummaryDTO>> getAllUsers() {
        log.info("GET /auth/users");
        return ResponseEntity.ok(authService.getAllUserSummaries());
    }

    /**
     * GET /auth/users/{id}
     * Returns a specific user by ID (Admin only).
     */
    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummaryDTO> getUserById(@PathVariable java.util.UUID id) {
        log.info("GET /auth/users/{}", id);
        return ResponseEntity.ok(authService.getUserById(id));
    }

    /**
     * PATCH /auth/users/{id}/status
     * Enables or disables a user account (Admin only).
     */
    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummaryDTO> updateUserStatus(
            @PathVariable java.util.UUID id,
            @RequestBody UserStatusRequest request) {
        log.info("PATCH /auth/users/{}/status — enabled={}", id, request.enabled());
        return ResponseEntity.ok(authService.updateUserStatus(id, request.enabled()));
    }
}

