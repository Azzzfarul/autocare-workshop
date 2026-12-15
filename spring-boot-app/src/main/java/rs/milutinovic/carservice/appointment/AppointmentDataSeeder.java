package rs.milutinovic.carservice.appointment;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.mechanic.Mechanic;
import rs.milutinovic.carservice.mechanic.MechanicRepository;
import rs.milutinovic.carservice.mechanic.Specialization;
import rs.milutinovic.carservice.servicecatalog.ServiceType;
import rs.milutinovic.carservice.servicecatalog.ServiceTypeRepository;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

import java.math.BigDecimal;

@Component
public class AppointmentDataSeeder implements CommandLineRunner {

    private final ServiceBayRepository bayRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final MechanicRepository mechanicRepository;

    public AppointmentDataSeeder(ServiceBayRepository bayRepository,
                                 CustomerRepository customerRepository,
                                 VehicleRepository vehicleRepository,
                                 ServiceTypeRepository serviceTypeRepository,
                                 MechanicRepository mechanicRepository) {
        this.bayRepository = bayRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.mechanicRepository = mechanicRepository;
    }

    @Override
    public void run(String... args) {
        // 1. Seed Service Bays (Module 2)
        if (bayRepository.count() == 0) {
            bayRepository.save(createBay("Bay 1", "General Service & Oil Change"));
            bayRepository.save(createBay("Bay 2", "Brakes & Suspension"));
            bayRepository.save(createBay("Bay 3", "Engine Diagnostics & Electrical"));
        }

        // 2. Seed sample Customers & Vehicles if empty (so Module 2 works standalone)
        if (customerRepository.count() == 0) {
            Customer c1 = customerRepository.save(Customer.builder()
                    .firstName("Nur")
                    .lastName("Insyirah")
                    .email("insyirah@example.com")
                    .phone("012-3456789")
                    .address("Kuala Lumpur")
                    .build());

            Customer c2 = customerRepository.save(Customer.builder()
                    .firstName("Ahmad")
                    .lastName("Zulkifli")
                    .email("ahmad@example.com")
                    .phone("019-8765432")
                    .address("Petaling Jaya")
                    .build());

            if (vehicleRepository.count() == 0) {
                vehicleRepository.save(Vehicle.builder()
                        .customer(c1)
                        .make("Proton")
                        .model("Saga")
                        .year(2022)
                        .vin("PL123456789012345")
                        .licensePlate("SAG2113")
                        .build());

                vehicleRepository.save(Vehicle.builder()
                        .customer(c2)
                        .make("Perodua")
                        .model("Myvi")
                        .year(2023)
                        .vin("PM987654321098765")
                        .licensePlate("VKA8821")
                        .build());
            }
        }

        // 3. Seed sample Services if empty
        if (serviceTypeRepository.count() == 0) {
            serviceTypeRepository.save(ServiceType.builder()
                    .code("OIL-01")
                    .name("Full Synthetic Oil Change")
                    .description("Engine oil and oil filter replacement")
                    .basePrice(new BigDecimal("180.00"))
                    .estimatedMinutes(45)
                    .build());

            serviceTypeRepository.save(ServiceType.builder()
                    .code("BRK-01")
                    .name("Brake Pad Replacement")
                    .description("Front and rear brake pad inspection and replacement")
                    .basePrice(new BigDecimal("250.00"))
                    .estimatedMinutes(60)
                    .build());

            serviceTypeRepository.save(ServiceType.builder()
                    .code("ENG-01")
                    .name("Full Engine Diagnostics")
                    .description("OBD2 computer scan and engine health check")
                    .basePrice(new BigDecimal("120.00"))
                    .estimatedMinutes(30)
                    .build());
        }

        // 4. Seed sample Mechanics if empty
        if (mechanicRepository.count() == 0) {
            Specialization[] specs = Specialization.values();
            Specialization firstSpec = specs.length > 0 ? specs[0] : null;
            Specialization secondSpec = specs.length > 1 ? specs[1] : firstSpec;

            mechanicRepository.save(Mechanic.builder()
                    .firstName("Hafiz")
                    .lastName("Rahman")
                    .specialization(firstSpec)
                    .active(true)
                    .build());

            mechanicRepository.save(Mechanic.builder()
                    .firstName("Kevin")
                    .lastName("Tan")
                    .specialization(secondSpec)
                    .active(true)
                    .build());
        }
    }

    private ServiceBay createBay(String name, String bayType) {
        ServiceBay bay = new ServiceBay();
        bay.setName(name);
        bay.setBayType(bayType);
        bay.setActive(true);
        return bay;
    }
}