package com.instabuy.oms.enums;

public enum OrderStatus {
    PENDING,
    APPROVED,
    DECLINED,
    SHIPPED,
    DELIVERED,
    PLACED,
    ACCEPTED,
    CANCELLED;

    public static OrderStatus normalize(OrderStatus status) {
        if (status == PLACED) return PENDING;
        if (status == ACCEPTED) return APPROVED;
        if (status == CANCELLED) return DECLINED;
        return status;
    }
}
