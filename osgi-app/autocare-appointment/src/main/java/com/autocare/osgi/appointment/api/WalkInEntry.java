package com.autocare.osgi.appointment.api;

import java.time.LocalDateTime;

public record WalkInEntry(
        long id,
        String queueNumber,
        String customerName,
        String phone,
        String vehiclePlate,
        String serviceName,
        WalkInStatus status,
        LocalDateTime checkInTime
) {}