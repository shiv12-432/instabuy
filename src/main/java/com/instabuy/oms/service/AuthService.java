package com.instabuy.oms.service;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.dto.AuthRequest;
import com.instabuy.oms.dto.AuthResponse;
import com.instabuy.oms.entity.User;
import com.instabuy.oms.enums.UserRole;
import com.instabuy.oms.repository.UserRepository;
import com.instabuy.oms.security.AuthTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration and login, enforcing role-based rules and OTP verification for sellers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final AuthTokenService authTokenService;

    private static final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * Registers a new user. Admin self-registration is blocked.
     * Seller registration requires a valid OTP. If the email exists and the role is SELLER, upgrades the account.
     */
    @Transactional
    public AuthResponse register(AuthRequest request) {
        log.info("Registering user with email: {}", request.getEmail());

        if (request.getRole() != null && request.getRole().equalsIgnoreCase(AppConstants.ROLE_ADMIN))
            throw new IllegalArgumentException(AppConstants.ADMIN_REGISTRATION_NOT_ALLOWED);

        if (request.getRole() != null && request.getRole().equalsIgnoreCase(AppConstants.ROLE_SELLER)) {
            if (request.getOtp() == null || !emailService.verifyOtp(request.getEmail(), request.getOtp()))
                throw new IllegalArgumentException(AppConstants.OTP_REQUIRED_FOR_SELLER);
        }

        var existingUser = userRepository.findByEmail(request.getEmail());
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (request.getRole() != null && request.getRole().equalsIgnoreCase(AppConstants.ROLE_SELLER)) {
                if (!passwordEncoder.matches(request.getPassword(), user.getPassword()))
                    throw new IllegalArgumentException(AppConstants.INVALID_CREDENTIALS);
                user.setName(request.getName());
                user.setRole(UserRole.SELLER);
                return buildAuthResponse(userRepository.save(user));
            }
            throw new IllegalArgumentException(AppConstants.EMAIL_ALREADY_REGISTERED);
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setName(request.getName());
        user.setRole(parseRole(request.getRole()));

        user = userRepository.save(user);
        log.info("User registered successfully: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    /** Validates credentials and returns a token pair on success. */
    public AuthResponse login(AuthRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword()))
            throw new IllegalArgumentException(AppConstants.INVALID_CREDENTIALS);

        log.info("Login successful for: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    /** Parses a role string to a UserRole enum, defaulting to CUSTOMER on unknown values. */
    private UserRole parseRole(String role) {
        try { return UserRole.valueOf(role.toUpperCase()); }
        catch (Exception e) {
            log.warn("Unknown role '{}', defaulting to CUSTOMER", role);
            return UserRole.CUSTOMER;
        }
    }

    /** Builds an AuthResponse containing access token, refresh token, and user details. */
    private AuthResponse buildAuthResponse(User user) {
        String token = authTokenService.generateToken(user.getId(), user.getEmail(), user.getRole());
        String refreshToken = authTokenService.generateRefreshToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(user.getId(), token, refreshToken, user.getEmail(), user.getName(), user.getRole().name());
    }
}
