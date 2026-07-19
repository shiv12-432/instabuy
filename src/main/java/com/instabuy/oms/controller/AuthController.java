package com.instabuy.oms.controller;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.dto.AuthRequest;
import com.instabuy.oms.dto.AuthResponse;
import com.instabuy.oms.security.AuthPrincipal;
import com.instabuy.oms.security.AuthTokenService;
import com.instabuy.oms.service.AuthService;
import com.instabuy.oms.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller exposing authentication endpoints: register, login, token refresh, and OTP flow.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final EmailService emailService;
    private final AuthTokenService authTokenService;

    @Value("${app.otp.resend-cooldown-seconds}")
    private int resendCooldownSeconds;

    @Value("${app.otp.validity-ms}")
    private long otpValidityMs;

    public AuthController(AuthService authService, EmailService emailService, AuthTokenService authTokenService) {
        this.authService = authService;
        this.emailService = emailService;
        this.authTokenService = authTokenService;
    }

    /** Registers a new user and sends a welcome email. */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody AuthRequest request) {
        log.debug("POST /api/auth/register - email: {}", request.getEmail());
        AuthResponse response = authService.register(request);
        emailService.sendWelcome(request.getEmail(), request.getName());
        return ResponseEntity.ok(response);
    }

    /** Authenticates a user and returns a JWT access + refresh token pair. */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request) {
        log.debug("POST /api/auth/login - email: {}", request.getEmail());
        return ResponseEntity.ok(authService.login(request));
    }

    /** Issues a new access token from a valid (non-expired) existing token. */
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> refresh(@RequestHeader("Authorization") String authorization) {
        log.debug("POST /api/auth/refresh");
        AuthPrincipal principal = authTokenService.requirePrincipal(authorization);
        String newToken = authTokenService.generateToken(principal.id(), principal.email(), principal.role());
        return ResponseEntity.ok(Map.of("token", newToken));
    }

    /** Generates and emails a 6-digit OTP to the supplied address; returns resend cooldown and validity for the frontend. */
    @PostMapping("/send-otp")
    public ResponseEntity<Map<String, Object>> sendOtp(@RequestBody Map<String, String> body) {
        String email   = body.getOrDefault("email",   "").trim();
        String name    = body.getOrDefault("name",    "").trim();
        String purpose = body.getOrDefault("purpose", AppConstants.OTP_PURPOSE_USER_REGISTRATION).trim();
        log.debug("POST /api/auth/send-otp - purpose: {}", purpose);
        if (email.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", AppConstants.EMAIL_REQUIRED));
        emailService.sendOtp(email, name, purpose);
        return ResponseEntity.ok(Map.of(
                "message", "OTP sent to " + email,
                "resendCooldownSeconds", resendCooldownSeconds,
                "otpValiditySeconds", otpValidityMs / 1000
        ));
    }

    /** Validates the OTP without consuming it (used for pre-submission checks). */
    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, String>> verifyOtp(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim();
        String otp   = body.getOrDefault("otp",   "").trim();
        log.debug("POST /api/auth/verify-otp");
        if (emailService.isOtpValid(email, otp))
            return ResponseEntity.ok(Map.of("message", AppConstants.OTP_VERIFIED));
        log.warn("OTP verification failed for email: {}", email);
        return ResponseEntity.badRequest().body(Map.of("error", AppConstants.INVALID_OR_EXPIRED_OTP));
    }
}
