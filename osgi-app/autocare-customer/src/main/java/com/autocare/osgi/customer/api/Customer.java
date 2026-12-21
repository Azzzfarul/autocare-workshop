package com.autocare.osgi.customer.api;

/** A customer on file. */
public record Customer(long id, String firstName, String lastName, String email, String phone) {

    public String fullName() {
        return firstName + " " + lastName;
    }
}
