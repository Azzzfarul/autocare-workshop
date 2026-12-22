package com.autocare.osgi.customer.api;

/**
 * A login, without its password.
 *
 * @param customerId the customer this login belongs to, or null for staff
 */
public record Account(String email, Role role, boolean enabled, Long customerId) {
}
