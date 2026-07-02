package com.hospital.authentication_service.service;

import com.hospital.authentication_service.domain.entity.User;
import com.hospital.authentication_service.domain.entity.VerificationToken;
import com.hospital.authentication_service.domain.entity.VerificationToken.TokenType;
import com.hospital.authentication_service.domain.enums.Role;
import com.hospital.authentication_service.dto.*;
import com.hospital.authentication_service.exception.*;
import com.hospital.authentication_service.repository.UserRepository;
import com.hospital.authentication_service.repository.VerificationTokenRepository;
import com.hospital.authentication_service.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final VerificationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    // -------------------------------------------------------------------------
    // Register
    // -------------------------------------------------------------------------

    @Transactional
    public void register(RegisterRequest request) {
        log.info("Processing registration for email={}", request.email());

        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email address is already registered: " + request.email());
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username is already taken: " + request.username());
        }

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(request.role())
                .enabled(false)
                .build();
        userRepository.save(user);
        log.info("User created with id={}", user.getId());

        String token = createVerificationToken(user, TokenType.EMAIL_VERIFICATION);
        emailService.sendVerificationEmail(user.getEmail(), user.getUsername(), token);
    }

    // -------------------------------------------------------------------------
    // Verify Email
    // -------------------------------------------------------------------------

    @Transactional
    public void verifyEmail(String token) {
        log.info("Verifying email with token={}", token);

        VerificationToken verificationToken = tokenRepository
                .findByTokenAndTokenType(token, TokenType.EMAIL_VERIFICATION)
                .orElseThrow(() -> new InvalidTokenException("Invalid or unknown verification token"));

        if (verificationToken.isUsed()) {
            throw new InvalidTokenException("Verification token has already been used");
        }
        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new TokenExpiredException("Verification link has expired. Please request a new one");
        }

        User user = verificationToken.getUser();
        user.setEnabled(true);
        userRepository.save(user);

        verificationToken.setUsed(true);
        tokenRepository.save(verificationToken);
        log.info("Email verified for userId={}", user.getId());
    }

    // -------------------------------------------------------------------------
    // Login
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email={}", request.email());

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!user.isEnabled()) {
            throw new AccountNotVerifiedException(
                    "Account not verified. Please check your email for the verification link");
        }

        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        log.info("Login successful for userId={}", user.getId());

        return AuthResponse.of(accessToken, refreshToken, jwtUtil.getAccessTokenExpiration());
    }

    // -------------------------------------------------------------------------
    // Refresh Token
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        log.info("Processing token refresh");

        if (!jwtUtil.validateToken(refreshToken)) {
            throw new InvalidTokenException("Refresh token is invalid or expired");
        }

        String tokenType = jwtUtil.extractTokenType(refreshToken);
        if (!"refresh".equals(tokenType)) {
            throw new InvalidTokenException("Provided token is not a refresh token");
        }

        String email = jwtUtil.extractSubject(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.isEnabled()) {
            throw new AccountNotVerifiedException("Account is not active");
        }

        String newAccessToken = jwtUtil.generateAccessToken(user);
        log.info("Token refreshed for userId={}", user.getId());

        return AuthResponse.of(newAccessToken, refreshToken, jwtUtil.getAccessTokenExpiration());
    }

    // -------------------------------------------------------------------------
    // Forgot Password
    // -------------------------------------------------------------------------

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        log.info("Password reset requested for email={}", request.email());

        // Always return 200 to avoid email enumeration attacks
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            // Invalidate existing reset tokens
            tokenRepository.deleteByUserIdAndTokenType(user.getId(), TokenType.PASSWORD_RESET);

            String token = createVerificationToken(user, TokenType.PASSWORD_RESET);
            emailService.sendPasswordResetEmail(user.getEmail(), user.getUsername(), token);
            log.info("Password reset email sent to userId={}", user.getId());
        });
    }

    // -------------------------------------------------------------------------
    // Reset Password
    // -------------------------------------------------------------------------

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        log.info("Processing password reset");

        VerificationToken verificationToken = tokenRepository
                .findByTokenAndTokenType(request.token(), TokenType.PASSWORD_RESET)
                .orElseThrow(() -> new InvalidTokenException("Invalid or unknown reset token"));

        if (verificationToken.isUsed()) {
            throw new InvalidTokenException("Password reset token has already been used");
        }
        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new TokenExpiredException("Password reset link has expired. Please request a new one");
        }

        User user = verificationToken.getUser();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        verificationToken.setUsed(true);
        tokenRepository.save(verificationToken);
        log.info("Password reset successful for userId={}", user.getId());
    }

    // -------------------------------------------------------------------------
    // Get Current User
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public UserInfoResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return mapToUserInfo(user);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String createVerificationToken(User user, TokenType tokenType) {
        String tokenValue = UUID.randomUUID().toString();
        VerificationToken verificationToken = VerificationToken.builder()
                .token(tokenValue)
                .user(user)
                .tokenType(tokenType)
                .expiresAt(LocalDateTime.now().plusHours(24))
                .used(false)
                .build();
        tokenRepository.save(verificationToken);
        return tokenValue;
    }

    private UserInfoResponse mapToUserInfo(User user) {
        return new UserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
