package com.autocare.osgi.customer.api;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Customers, vehicles and vehicle records. Other bundles get it with {@code @Reference CustomerService customers;}.
 *
 * <p>Every method that breaks a business rule throws {@link CustomerException} with a readable message.
 */
public interface CustomerService {

    // ----- UC1.5: customers and vehicles -----

    Customer addCustomer(String firstName, String lastName, String email, String phone);

    Customer updateCustomer(long id, String firstName, String lastName, String email, String phone);

    /** Refused while the customer has vehicles or appears in an ownership history. */
    void deleteCustomer(long id);

    Customer getCustomer(long id);

    Optional<Customer> findCustomerByEmail(String email);

    /** Finds customers by name, email, phone or the plate of a vehicle they own. Empty text lists everyone. */
    List<Customer> searchCustomers(String text);

    Vehicle addVehicle(long ownerId, String plate, String make, String model, int year, String vin);

    /** Changes the details only. The owner changes through {@link #transferOwner}. */
    Vehicle updateVehicle(String plate, String make, String model, int year, String vin);

    /** Refused once the vehicle has mileage readings or an ownership history. */
    void deleteVehicle(String plate);

    Vehicle getVehicle(String plate);

    /** Finds vehicles by plate, VIN, make and model, or owner name. Empty text lists all. */
    List<Vehicle> searchVehicles(String text);

    List<Vehicle> vehiclesOf(long ownerId);

    // ----- UC1.2: service history -----

    /** Empty when the work order module is not running. */
    Optional<List<ServiceRecord>> serviceHistory(String plate);

    // ----- UC1.6: update owner after a JPJ transfer -----

    OwnershipTransfer transferOwner(String plate, long newOwnerId, String jpjReference, LocalDate date, String recordedBy);

    /** Newest first. */
    List<OwnershipTransfer> ownershipHistory(String plate);

    // ----- UC1.3: road tax and insurance -----

    /** Expired or soon-to-expire documents of these vehicles, most urgent first. */
    List<DocumentExpiry> expiryAlerts(Collection<Vehicle> vehicles);

    List<DocumentExpiry> documentsOf(String plate);

    Vehicle renewDocument(String plate, VehicleDocument document, LocalDate newExpiry);

    // ----- UC1.4: mileage and next service -----

    MileageReading addMileage(String plate, int km, LocalDate date, String note, boolean serviced);

    /** Oldest first. */
    List<MileageReading> mileageLog(String plate);

    ServicePrediction predictNextService(String plate);
}
