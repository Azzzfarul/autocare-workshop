package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.Customer;
import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.CustomerService;
import com.autocare.osgi.customer.api.DocumentExpiry;
import com.autocare.osgi.customer.api.ExpiryStatus;
import com.autocare.osgi.customer.api.MileageReading;
import com.autocare.osgi.customer.api.OwnershipTransfer;
import com.autocare.osgi.customer.api.ServicePrediction;
import com.autocare.osgi.customer.api.ServiceRecord;
import com.autocare.osgi.customer.api.Vehicle;
import com.autocare.osgi.customer.api.VehicleDocument;
import com.autocare.osgi.customer.api.WorkOrderLookup;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.component.annotations.ReferencePolicyOption;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * In-memory implementation of {@link CustomerService}, registered in the OSGi service registry by Declarative
 * Services. It is immediate because DS otherwise drops a component nobody is using, and the data with it.
 * Methods are synchronized, so each rule check and the change after it happen as one step.
 */
@Component(service = CustomerService.class, immediate = true)
public class CustomerServiceImpl implements CustomerService {

    private static final int MAX_KM = 2_000_000;
    private static final int MAX_REFERENCE_LENGTH = 50;

    private final Map<Long, Customer> customers = new TreeMap<>();
    private final Map<String, Vehicle> vehicles = new TreeMap<>();
    private final Map<String, List<MileageReading>> mileage = new TreeMap<>();
    private final Map<String, List<Transfer>> transfers = new TreeMap<>();
    private long lastCustomerId;

    /**
     * Optional and dynamic: this bundle works without the work order bundle, and Declarative Services sets or clears
     * the field when that bundle starts or stops.
     */
    @Reference(
            cardinality = ReferenceCardinality.OPTIONAL,
            policy = ReferencePolicy.DYNAMIC,
            policyOption = ReferencePolicyOption.GREEDY)
    volatile WorkOrderLookup workOrders;

    /** Keeps the customer ids next to the transfer, so a past owner cannot be deleted. */
    private record Transfer(long fromId, long toId, OwnershipTransfer details) {
    }

    /** Loads demo data when the bundle starts, so the Gogo commands have something to show. */
    @Activate
    void activate() {
        DemoData.load(this);
    }

    // ----- UC1.5: customers and vehicles -----

    @Override
    public synchronized Customer addCustomer(String firstName, String lastName, String email, String phone) {
        Customer customer = checked(lastCustomerId + 1, firstName, lastName, email, phone);
        customers.put(++lastCustomerId, customer);
        return customer;
    }

    @Override
    public synchronized Customer updateCustomer(long id, String firstName, String lastName, String email, String phone) {
        getCustomer(id);
        Customer customer = checked(id, firstName, lastName, email, phone);
        customers.put(id, customer);
        return customer;
    }

    @Override
    public synchronized void deleteCustomer(long id) {
        getCustomer(id);
        if (!vehiclesOf(id).isEmpty()) {
            throw new CustomerException("Customer " + id + " still has vehicles. Remove the vehicles first");
        }
        if (transfers.values().stream().flatMap(List::stream).anyMatch(t -> t.fromId() == id || t.toId() == id)) {
            throw new CustomerException("Customer " + id + " is part of an ownership history, so the record is kept");
        }
        customers.remove(id);
    }

    @Override
    public synchronized Customer getCustomer(long id) {
        Customer customer = customers.get(id);
        if (customer == null) {
            throw new CustomerException("No customer " + id);
        }
        return customer;
    }

    @Override
    public synchronized Optional<Customer> findCustomerByEmail(String email) {
        return customers.values().stream().filter(c -> c.email().equalsIgnoreCase(email.strip())).findFirst();
    }

    @Override
    public synchronized List<Customer> searchCustomers(String text) {
        return customers.values().stream()
                .filter(c -> matches(text, Stream.concat(Stream.of(c.fullName(), c.email(), c.phone()),
                        vehiclesOf(c.id()).stream().map(Vehicle::plate))))
                .toList();
    }

    @Override
    public synchronized Vehicle addVehicle(long ownerId, String plate, String make, String model, int year, String vin) {
        getCustomer(ownerId);
        String key = key(plate);
        if (!key.matches("[A-Z0-9-]{4,15}")) {
            throw new CustomerException("The plate must be 4 to 15 letters, digits or hyphens");
        }
        if (vehicles.containsKey(key)) {
            throw new CustomerException("A vehicle with plate " + key + " already exists");
        }
        return save(checked(new Vehicle(key, ownerId, make, model, year, vin, LocalDate.now(), null, null)));
    }

    @Override
    public synchronized Vehicle updateVehicle(String plate, String make, String model, int year, String vin) {
        Vehicle v = getVehicle(plate);
        return save(checked(new Vehicle(v.plate(), v.ownerId(), make, model, year, vin, v.registeredOn(),
                v.roadTaxExpiry(), v.insuranceExpiry())));
    }

    @Override
    public synchronized void deleteVehicle(String plate) {
        String key = getVehicle(plate).plate();
        if (!mileageLog(key).isEmpty() || !ownershipHistory(key).isEmpty()) {
            throw new CustomerException(key + " has mileage or ownership history, so the record is kept");
        }
        vehicles.remove(key);
    }

    @Override
    public synchronized Vehicle getVehicle(String plate) {
        Vehicle vehicle = vehicles.get(key(plate));
        if (vehicle == null) {
            throw new CustomerException("No vehicle " + key(plate));
        }
        return vehicle;
    }

    @Override
    public synchronized List<Vehicle> searchVehicles(String text) {
        return vehicles.values().stream()
                .filter(v -> matches(text, Stream.of(v.plate(), v.vin(), v.make() + " " + v.model(),
                        getCustomer(v.ownerId()).fullName())))
                .toList();
    }

    @Override
    public synchronized List<Vehicle> vehiclesOf(long ownerId) {
        return vehicles.values().stream().filter(v -> v.ownerId() == ownerId).toList();
    }

    // ----- UC1.2: service history -----

    @Override
    public Optional<List<ServiceRecord>> serviceHistory(String plate) {
        String key = getVehicle(plate).plate();
        return Optional.ofNullable(workOrders).map(lookup -> lookup.serviceHistory(key));
    }

    // ----- UC1.6: update owner after a JPJ transfer -----

    @Override
    public synchronized OwnershipTransfer transferOwner(String plate, long newOwnerId, String jpjReference,
                                                        LocalDate date, String recordedBy) {
        Vehicle v = getVehicle(plate);
        Customer oldOwner = getCustomer(v.ownerId());
        Customer newOwner = getCustomer(newOwnerId);
        if (jpjReference.isBlank() || jpjReference.strip().length() > MAX_REFERENCE_LENGTH) {
            throw new CustomerException("Enter the JPJ transfer reference (up to " + MAX_REFERENCE_LENGTH + " characters)");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new CustomerException("The transfer date cannot be in the future");
        }
        if (oldOwner.id() == newOwner.id()) {
            throw new CustomerException("The new owner must be different from the current owner");
        }
        WorkOrderLookup lookup = workOrders; // read once: the service can go away at any time
        if (lookup != null && lookup.hasOpenWorkOrder(v.plate())) {
            throw new CustomerException(v.plate() + " has an open work order. Complete or cancel it before changing the owner");
        }
        save(new Vehicle(v.plate(), newOwner.id(), v.make(), v.model(), v.year(), v.vin(), v.registeredOn(),
                v.roadTaxExpiry(), v.insuranceExpiry()));
        OwnershipTransfer transfer = new OwnershipTransfer(v.plate(), oldOwner.fullName(), newOwner.fullName(), date,
                jpjReference.strip(), recordedBy, lookup != null);
        transfers.computeIfAbsent(v.plate(), p -> new ArrayList<>())
                .add(0, new Transfer(oldOwner.id(), newOwner.id(), transfer));
        return transfer;
    }

    @Override
    public synchronized List<OwnershipTransfer> ownershipHistory(String plate) {
        return transfers.getOrDefault(key(plate), List.of()).stream().map(Transfer::details).toList();
    }

    // ----- UC1.3: road tax and insurance -----

    @Override
    public List<DocumentExpiry> expiryAlerts(Collection<Vehicle> of) {
        return of.stream()
                .flatMap(v -> documentsOf(v.plate()).stream())
                .filter(d -> d.status().needsAttention())
                .sorted(Comparator.comparing(DocumentExpiry::expiry))
                .toList();
    }

    @Override
    public List<DocumentExpiry> documentsOf(String plate) {
        Vehicle v = getVehicle(plate);
        LocalDate today = LocalDate.now();
        return List.of(
                new DocumentExpiry(v.plate(), VehicleDocument.ROAD_TAX, v.roadTaxExpiry(),
                        ExpiryStatus.of(v.roadTaxExpiry(), today)),
                new DocumentExpiry(v.plate(), VehicleDocument.INSURANCE, v.insuranceExpiry(),
                        ExpiryStatus.of(v.insuranceExpiry(), today)));
    }

    @Override
    public Vehicle renewDocument(String plate, VehicleDocument document, LocalDate newExpiry) {
        if (!newExpiry.isAfter(LocalDate.now())) {
            throw new CustomerException("The new expiry date must be in the future");
        }
        return setExpiry(plate, document, newExpiry);
    }

    /** Without the future-date rule, so the demo data can include an expired document. */
    synchronized Vehicle setExpiry(String plate, VehicleDocument document, LocalDate expiry) {
        Vehicle v = getVehicle(plate);
        boolean roadTax = document == VehicleDocument.ROAD_TAX;
        return save(new Vehicle(v.plate(), v.ownerId(), v.make(), v.model(), v.year(), v.vin(), v.registeredOn(),
                roadTax ? expiry : v.roadTaxExpiry(), roadTax ? v.insuranceExpiry() : expiry));
    }

    // ----- UC1.4: mileage and next service -----

    @Override
    public synchronized MileageReading addMileage(String plate, int km, LocalDate date, String note, boolean serviced) {
        String key = getVehicle(plate).plate();
        if (km < 0 || km > MAX_KM) {
            throw new CustomerException("Mileage must be between 0 and " + MAX_KM + " km");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new CustomerException("The reading date cannot be in the future");
        }
        // an older reading may be added later, so compare with the readings on both sides of its date
        for (MileageReading other : mileageLog(key)) {
            if (!other.date().isAfter(date) && other.km() > km) {
                throw new CustomerException("Mileage cannot be lower than the " + other.km() + " km recorded on " + other.date());
            }
            if (other.date().isAfter(date) && other.km() < km) {
                throw new CustomerException("Mileage cannot be higher than the " + other.km() + " km recorded later, on " + other.date());
            }
        }
        MileageReading reading = new MileageReading(km, date, note, serviced);
        mileage.computeIfAbsent(key, p -> new ArrayList<>()).add(reading);
        return reading;
    }

    @Override
    public synchronized List<MileageReading> mileageLog(String plate) {
        return mileage.getOrDefault(key(plate), List.of()).stream()
                .sorted(Comparator.comparing(MileageReading::date).thenComparing(MileageReading::km))
                .toList();
    }

    @Override
    public synchronized ServicePrediction predictNextService(String plate) {
        return ServicePredictor.predict(mileageLog(plate), getVehicle(plate).registeredOn());
    }

    // ----- helpers -----

    private Vehicle save(Vehicle vehicle) {
        vehicles.put(vehicle.plate(), vehicle);
        return vehicle;
    }

    private Customer checked(long id, String firstName, String lastName, String email, String phone) {
        if (Stream.of(firstName, lastName, email, phone).anyMatch(String::isBlank)) {
            throw new CustomerException("Name, email and phone are required");
        }
        if (!email.strip().matches("[^@\\s]+@[^@\\s]+")) {
            throw new CustomerException(email + " is not a valid email");
        }
        if (findCustomerByEmail(email).filter(other -> other.id() != id).isPresent()) {
            throw new CustomerException("A customer with email " + email.strip() + " already exists");
        }
        return new Customer(id, firstName.strip(), lastName.strip(), email.strip(), phone.strip());
    }

    private Vehicle checked(Vehicle v) {
        String vin = v.vin().strip().toUpperCase(Locale.ROOT);
        if (v.make().isBlank() || v.model().isBlank()) {
            throw new CustomerException("Make and model are required");
        }
        if (v.year() < 1950 || v.year() > 2100) {
            throw new CustomerException("The year must be between 1950 and 2100");
        }
        if (!vin.matches("[A-HJ-NPR-Z0-9]{17}")) {
            throw new CustomerException("The VIN must be 17 letters and digits, without I, O or Q");
        }
        if (vehicles.values().stream().anyMatch(other -> other.vin().equals(vin) && !other.plate().equals(v.plate()))) {
            throw new CustomerException("A vehicle with VIN " + vin + " already exists");
        }
        return new Vehicle(v.plate(), v.ownerId(), v.make().strip(), v.model().strip(), v.year(), vin,
                v.registeredOn(), v.roadTaxExpiry(), v.insuranceExpiry());
    }

    private static boolean matches(String text, Stream<String> values) {
        String wanted = text.strip().toLowerCase(Locale.ROOT);
        return values.anyMatch(value -> value.toLowerCase(Locale.ROOT).contains(wanted));
    }

    private static String key(String plate) {
        return plate.strip().toUpperCase(Locale.ROOT);
    }
}
