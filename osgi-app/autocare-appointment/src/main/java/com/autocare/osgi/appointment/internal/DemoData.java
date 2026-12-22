package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.appointment.api.AppointmentService;
import com.autocare.osgi.appointment.api.ServiceBay;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDate;

@Component(immediate = true)
public class DemoData {

    @Reference
    private AppointmentService appointmentService;

    @Activate
    void start() {
        if (appointmentService.listBays().isEmpty()) {
            ServiceBay bay1 = appointmentService.addBay("Bay 1", "General Service & Oil Change");
            appointmentService.addBay("Bay 2", "Brakes & Suspension");
            appointmentService.addBay("Bay 3", "Engine Diagnostics & Electrical");

            LocalDate tomorrow = LocalDate.now().plusDays(1);
            appointmentService.bookAppointment(
                    1L, "Nur Insyirah", 1L, "SAG2113",
                    "Full Synthetic Oil Change", bay1.id(),
                    "Hafiz Rahman", tomorrow, "09:00", "Demo appointment"
            );
        }
    }
}