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
import java.util.Optional;
import java.util.Random;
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
    public void registerPatient(RegisterRequest request) {
        log.info("Processing patient self-registration for email={}", request.email());
        if (request.role() != Role.PATIENT) {
            throw new IllegalArgumentException(
                    "Self-registration is restricted to role PATIENT. " +
                    "Staff accounts must be created by an administrator.");
        }
        register(request);
    }

    @Transactional
    public void bootstrapAdmin(RegisterRequest request) {
        log.info("Processing bootstrap admin registration for email={}", request.email());
        
        Optional<User> existingUser = userRepository.findByEmail(request.email());
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            user.setRole(Role.ADMIN);
            user.setPassword(passwordEncoder.encode(request.password()));
            user.setEnabled(true);
            userRepository.save(user);
            log.info("Updated existing user to active ADMIN for email={}", request.email());
            return;
        }

        Optional<User> existingUsername = userRepository.findByUsername(request.username());
        if (existingUsername.isPresent()) {
            User user = existingUsername.get();
            user.setRole(Role.ADMIN);
            user.setPassword(passwordEncoder.encode(request.password()));
            user.setEnabled(true);
            userRepository.save(user);
            log.info("Updated existing user to active ADMIN for username={}", request.username());
            return;
        }

        User adminUser = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.ADMIN)
                .enabled(true)
                .build();
        userRepository.save(adminUser);
        log.info("Created and enabled initial ADMIN account for email={}", request.email());
    }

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

        String otp = generateAndSaveOtp(user, TokenType.EMAIL_VERIFICATION);
        emailService.sendVerificationEmail(user.getEmail(), user.getUsername(), otp);
    }

    // -------------------------------------------------------------------------
    // Verify OTP
    // -------------------------------------------------------------------------

    @Transactional
    public void verifyOtp(String email, String otp) {
        log.info("Verifying OTP for email={}", email);

        VerificationToken verificationToken = tokenRepository
                .findByUser_EmailAndTokenAndTokenType(email, otp, TokenType.EMAIL_VERIFICATION)
                .orElseThrow(() -> new InvalidTokenException("Invalid OTP"));

        if (verificationToken.isUsed()) {
            throw new InvalidTokenException("Invalid OTP");
        }
        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new TokenExpiredException("OTP has expired, please request a new one");
        }

        User user = verificationToken.getUser();
        user.setEnabled(true);
        userRepository.save(user);

        verificationToken.setUsed(true);
        tokenRepository.save(verificationToken);
        log.info("OTP verified, account enabled for userId={}", user.getId());
    }

    // -------------------------------------------------------------------------
    // Resend OTP
    // -------------------------------------------------------------------------

    @Transactional
    public void resendOtp(String email) {
        log.info("Resend OTP requested for email={}", email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with that email address"));

        if (user.isEnabled()) {
            throw new IllegalArgumentException("This account is already verified. Please log in.");
        }

        // Invalidate existing EMAIL_VERIFICATION tokens
        tokenRepository.deleteByUserIdAndTokenType(user.getId(), TokenType.EMAIL_VERIFICATION);

        String otp = generateAndSaveOtp(user, TokenType.EMAIL_VERIFICATION);
        emailService.sendVerificationEmail(user.getEmail(), user.getUsername(), otp);
        log.info("New OTP sent for userId={}", user.getId());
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
            String otp = generateAndSaveOtp(user, TokenType.PASSWORD_RESET);
            emailService.sendPasswordResetEmail(user.getEmail(), user.getUsername(), otp);
            log.info("Password reset OTP sent to userId={}", user.getId());
        });
    }

    // -------------------------------------------------------------------------
    // Reset Password
    // -------------------------------------------------------------------------

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        log.info("Processing password reset for email={}", request.email());

        VerificationToken verificationToken = tokenRepository
                .findByUser_EmailAndTokenAndTokenType(request.email(), request.otp(), TokenType.PASSWORD_RESET)
                .orElseThrow(() -> new InvalidTokenException("Invalid OTP"));

        if (verificationToken.isUsed()) {
            throw new InvalidTokenException("Invalid OTP");
        }
        if (verificationToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new TokenExpiredException("OTP has expired, please request a new one");
        }

        User user = verificationToken.getUser();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        verificationToken.setUsed(true);
        tokenRepository.save(verificationToken);
        log.info("Password reset successful for userId={}", user.getId());
    }

    // -------------------------------------------------------------------------
    // Resend Password Reset OTP
    // -------------------------------------------------------------------------

    @Transactional
    public void resendPasswordResetOtp(String email) {
        log.info("Resend password reset OTP requested for email={}", email);
        // Return silently if email doesn't exist (avoid enumeration)
        userRepository.findByEmail(email).ifPresent(user -> {
            String otp = generateAndSaveOtp(user, TokenType.PASSWORD_RESET);
            emailService.sendPasswordResetEmail(user.getEmail(), user.getUsername(), otp);
            log.info("New password reset OTP sent to userId={}", user.getId());
        });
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
    // Get All Users (Admin)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public java.util.List<UserSummaryDTO> getAllUserSummaries() {
        return userRepository.findAll().stream()
                .map(user -> new UserSummaryDTO(
                        user.getId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getRole(),
                        user.isEnabled(),
                        user.getCreatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public UserSummaryDTO getUserById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        return new UserSummaryDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }

    @Transactional
    public UserSummaryDTO updateUserStatus(UUID id, boolean enabled) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
        user.setEnabled(enabled);
        User updated = userRepository.save(user);
        log.info("Updated user status: id={}, enabled={}", id, enabled);
        return new UserSummaryDTO(
                updated.getId(),
                updated.getUsername(),
                updated.getEmail(),
                updated.getRole(),
                updated.isEnabled(),
                updated.getCreatedAt()
        );
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String generateAndSaveOtp(User user, TokenType tokenType) {
        // Invalidate any existing tokens of this type first
        tokenRepository.deleteByUserIdAndTokenType(user.getId(), tokenType);

        String otp = String.format("%06d", new Random().nextInt(1_000_000));
        VerificationToken verificationToken = VerificationToken.builder()
                .token(otp)
                .user(user)
                .tokenType(tokenType)
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .used(false)
                .build();
        tokenRepository.save(verificationToken);
        return otp;
    }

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
