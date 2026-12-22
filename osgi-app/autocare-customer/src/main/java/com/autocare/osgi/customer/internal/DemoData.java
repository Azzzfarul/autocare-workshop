package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.AccountService;
import com.autocare.osgi.customer.api.Role;
import com.autocare.osgi.customer.api.VehicleDocument;

import java.time.LocalDate;

/** Same demo data as the Spring Boot version, so both component models can be shown side by side. */
final class DemoData {

    private DemoData() {
    }

    static void load(CustomerServiceImpl service) {
        LocalDate today = LocalDate.now();
        long insyirah = service.addCustomer("Nur", "Insyirah", "insyirah@example.com", "012-3456789").id();
        long ahmad = service.addCustomer("Ahmad", "Zulkifli", "ahmad@example.com", "019-8765432").id();

        service.addVehicle(insyirah, "SAG2113", "Proton", "Saga", 2022, "PL123456789012345");
        service.setExpiry("SAG2113", VehicleDocument.ROAD_TAX, today.plusMonths(4));
        service.setExpiry("SAG2113", VehicleDocument.INSURANCE, today.minusDays(5));

        service.addVehicle(ahmad, "VKA8821", "Perodua", "Myvi", 2023, "PM987654321098765");
        service.setExpiry("VKA8821", VehicleDocument.ROAD_TAX, today.plusDays(12));
        service.setExpiry("VKA8821", VehicleDocument.INSURANCE, today.plusMonths(7));
        service.addMileage("VKA8821", 41_200, today.minusDays(120), "Full synthetic oil change", true);
        service.addMileage("VKA8821", 45_100, today.minusDays(60), "Tyre rotation", false);
        service.addMileage("VKA8821", 48_700, today.minusDays(5), "", false);
    }

    /** shortcut: well-known demo passwords, remove before any real deployment. */
    static void loadAccounts(AccountService accounts) {
        accounts.createStaff("admin@example.com", "admin123", Role.ADMIN);
        accounts.createStaff("advisor@example.com", "advisor123", Role.SERVICE_ADVISOR);
        accounts.register("Ahmad", "Zulkifli", "ahmad@example.com", "019-8765432", "customer123");
    }
}
