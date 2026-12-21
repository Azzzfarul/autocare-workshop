package com.autocare.osgi.customer.api;

/** What an account may do. */
public enum Role {
    ADMIN,
    SERVICE_ADVISOR,
    CUSTOMER;

    public boolean isStaff() {
        return this != CUSTOMER;
    }
}
