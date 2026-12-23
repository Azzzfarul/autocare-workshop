package com.autocare.osgi.appointment.api;

public record ServiceBay(
        long id,
        String name,
        String bayType,
        boolean active
) {}