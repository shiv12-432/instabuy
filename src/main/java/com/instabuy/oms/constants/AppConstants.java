package com.instabuy.oms.constants;

/**
 * Centralises application-wide string constants for error messages,
 * preventing magic strings from being scattered across the codebase.
 */
public final class AppConstants {

    private AppConstants() {}

    // --- Roles ---
    public static final String ROLE_ADMIN  = "ADMIN";
    public static final String ROLE_SELLER = "SELLER";

    // --- JWT claim keys ---
    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLE  = "role";
    public static final String BEARER_PREFIX = "Bearer ";

    // --- OTP purposes ---
    public static final String OTP_PURPOSE_SELLER_REGISTRATION = "Seller Registration";
    public static final String OTP_PURPOSE_USER_REGISTRATION   = "User Registration";
    public static final String OTP_PURPOSE_PAYMENT             = "Payment";
    public static final String EMAIL_ALREADY_REGISTERED       = "Email already registered";
    public static final String INVALID_CREDENTIALS            = "Invalid email or password";
    public static final String ADMIN_REGISTRATION_NOT_ALLOWED = "Admin accounts cannot be created through registration.";
    public static final String OTP_REQUIRED_FOR_SELLER        = "Valid OTP verification is required for seller registration.";
    public static final String SELLER_ACCESS_REQUIRED         = "Seller access is required";
    public static final String ADMIN_ACCESS_REQUIRED          = "Admin access is required";
    public static final String INVALID_TOKEN                  = "Invalid or expired token";
    public static final String AUTH_HEADER_REQUIRED           = "Authorization header is required";
    public static final String EMAIL_REQUIRED                 = "Email is required";
    public static final String OTP_VERIFIED                   = "verified";
    public static final String INVALID_OR_EXPIRED_OTP         = "Invalid or expired OTP";

    // --- Product error messages ---
    public static final String PRODUCT_NOT_FOUND             = "Product not found: ";
    public static final String PRODUCT_NOT_BELONGS_TO_SELLER = "Product does not belong to this seller";
    public static final String INSUFFICIENT_STOCK            = "Insufficient stock for product: ";
    public static final int     MAX_DISCOUNT_PERCENT          = 95;

    // --- Order error messages ---
    public static final String ORDER_NOT_FOUND               = "Order not found: ";
    public static final String ONLY_PLACED_ORDERS_CANCELLED  = "Only placed orders can be cancelled";
    public static final String ONLY_PENDING_CAN_BE_APPROVED  = "Only PENDING orders can be approved";
    public static final String ONLY_APPROVED_CAN_BE_SHIPPED  = "Only APPROVED orders can be shipped";
    public static final String ONLY_SHIPPED_CAN_BE_DELIVERED = "Only SHIPPED orders can be delivered";
    public static final String ONLY_DECLINED_CAN_BE_RESTORED = "Only DECLINED orders can be restored";
    public static final String ORDER_NOT_BELONGS_TO_SELLER   = "Order does not belong to this seller";
    public static final String SELLER_STATUS_INVALID         = "Sellers can only approve orders or mark approved orders as shipped";
    public static final String UNSUPPORTED_SELLER_STATUS     = "Unsupported seller status update";
    public static final String ADMIN_OR_SELLER_REQUIRED      = "Admin or seller access is required to list all orders";
    public static final String USER_NOT_FOUND                = "User not found";
    public static final String CANCEL_OWN_ORDERS_ONLY        = "You can only cancel your own orders";
    public static final String CANCEL_PENDING_ONLY           = "You can only cancel orders that are still pending";
    public static final String NO_ITEMS_PROVIDED             = "No items provided";
    public static final String CUSTOMER_NAME_REQUIRED        = "Customer name required";

    // --- Payment error messages ---
    public static final String PAYMENT_NOT_FOUND = "Payment not found: ";

    // --- Shipment error messages ---
    public static final String INVALID_SHIPMENT_PACKAGE   = "Choose a valid shipment package";
    public static final String SHIPMENT_PACKAGE_NOT_FOUND = "Shipment package request not found: ";
    public static final String ADMIN_APPROVE_REJECT_ONLY  = "Admin can only approve or reject package requests";
}
