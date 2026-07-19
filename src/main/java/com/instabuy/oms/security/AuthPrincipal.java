package com.instabuy.oms.security;

import com.instabuy.oms.enums.UserRole;

/**
 * Immutable representation of an authenticated user extracted from a validated JWT.
 */
public record AuthPrincipal(Long id, String email, UserRole role) {

    /** Returns true if the user holds the SELLER role. */
    public boolean isSeller() {
        return role == UserRole.SELLER;
    }

    /** Returns true if the user holds the ADMIN role. */
    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
