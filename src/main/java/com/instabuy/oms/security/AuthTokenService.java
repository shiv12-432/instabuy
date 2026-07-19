package com.instabuy.oms.security;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/**
 * Issues and validates HMAC-SHA256 JWT tokens for authentication and authorisation.
 * Provides role-enforcing helpers (requireSeller, requireAdmin) used across controllers.
 */
@Slf4j
@Component
public class AuthTokenService {

    private final Key signingKey;
    private final long expiryMs;
    private final long refreshExpiryMs;

    public AuthTokenService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiry-ms}") long expiryMs,
            @Value("${jwt.refresh-expiry-ms}") long refreshExpiryMs) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiryMs = expiryMs;
        this.refreshExpiryMs = refreshExpiryMs;
    }

    /** Generates a short-lived access token for the given user. */
    public String generateToken(Long id, String email, UserRole role) {
        return buildToken(id, email, role, expiryMs);
    }

    /** Generates a long-lived refresh token for the given user. */
    public String generateRefreshToken(Long id, String email, UserRole role) {
        return buildToken(id, email, role, refreshExpiryMs);
    }

    /** Extracts and validates the token from the Authorization header, returning the caller's principal. */
    public AuthPrincipal requirePrincipal(String authorizationHeader) {
        return decode(extractToken(authorizationHeader));
    }

    /** Validates the token and throws if the caller is not a SELLER. */
    public AuthPrincipal requireSeller(String authorizationHeader) {
        AuthPrincipal principal = requirePrincipal(authorizationHeader);
        if (!principal.isSeller()) throw new IllegalArgumentException(AppConstants.SELLER_ACCESS_REQUIRED);
        return principal;
    }

    /** Validates the token and throws if the caller is not an ADMIN. */
    public AuthPrincipal requireAdmin(String authorizationHeader) {
        AuthPrincipal principal = requirePrincipal(authorizationHeader);
        if (!principal.isAdmin()) throw new IllegalArgumentException(AppConstants.ADMIN_ACCESS_REQUIRED);
        return principal;
    }

    /** Builds a signed JWT with the given subject, claims, and TTL. */
    private String buildToken(Long id, String email, UserRole role, long ttlMs) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(String.valueOf(id))
                .claim(AppConstants.CLAIM_EMAIL, email)
                .claim(AppConstants.CLAIM_ROLE, role.name())
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + ttlMs))
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Parses and validates a JWT, returning an AuthPrincipal; throws on invalid or expired tokens. */
    private AuthPrincipal decode(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return new AuthPrincipal(
                    Long.valueOf(claims.getSubject()),
                    claims.get(AppConstants.CLAIM_EMAIL, String.class),
                    UserRole.valueOf(claims.get(AppConstants.CLAIM_ROLE, String.class))
            );
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            throw new IllegalArgumentException(AppConstants.INVALID_TOKEN);
        }
    }

    /** Strips the "Bearer " prefix from the Authorization header value. */
    private String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank())
            throw new IllegalArgumentException(AppConstants.AUTH_HEADER_REQUIRED);
        return authorizationHeader.startsWith(AppConstants.BEARER_PREFIX)
                ? authorizationHeader.substring(7).trim()
                : authorizationHeader.trim();
    }
}
