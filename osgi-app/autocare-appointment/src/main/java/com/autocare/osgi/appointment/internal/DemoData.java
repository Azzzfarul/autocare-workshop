package com.autocare.osgi.appointment.internal;

import java.time.LocalDate;

import com.autocare.osgi.appointment.api.ServiceBay;

final class DemoData {

    private DemoData() {
    }

    static void load(AppointmentServiceImpl service) {
        if (!service.listBays().isEmpty()) {
            return;
        }
        ServiceBay bay1 = service.addBay("Bay 1", "General Service & Oil Change");
        ServiceBay bay2 = service.addBay("Bay 2", "Brakes & Suspension");
        service.addBay("Bay 3", "Engine Diagnostics & Electrical");

        service.bookAppointment(
                "SAG2113", "Full Synthetic Oil Change", bay1.id(),
                "Hafiz Rahman", LocalDate.now().plusDays(1), "09:00", "Demo appointment (reminder)"
        );
        service.bookAppointment(
                "VKA8821", "Brake Pad Replacement", bay2.id(),
                "Kevin Tan", LocalDate.now().plusDays(3), "11:00", "Demo appointment (reschedule/cancel)"
        );
    }
}