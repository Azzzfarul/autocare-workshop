package com.autocare.osgi.customer.api;

/** A business rule was broken. The message is written for the user. */
public class CustomerException extends RuntimeException {

    public CustomerException(String message) {
        super(message);
    }
}
