package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.Account;
import com.autocare.osgi.customer.api.AccountService;
import com.autocare.osgi.customer.api.Customer;
import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.CustomerService;
import com.autocare.osgi.customer.api.DocumentExpiry;
import com.autocare.osgi.customer.api.MileageReading;
import com.autocare.osgi.customer.api.OwnershipTransfer;
import com.autocare.osgi.customer.api.Role;
import com.autocare.osgi.customer.api.ServicePrediction;
import com.autocare.osgi.customer.api.ServiceRecord;
import com.autocare.osgi.customer.api.Vehicle;
import com.autocare.osgi.customer.api.VehicleDocument;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Gogo shell commands for Module 1. They only know the service interfaces, which Declarative Services injects.
 * Log in first: like the web pages, each command checks the role of the logged-in user.
 *
 * <pre>
 * Everyone
 *   customer:register Siti Aminah siti@example.com 013-2223344 siti12345       UC1.1
 *   customer:login advisor@example.com advisor123                              UC1.1
 *   customer:logout
 * Customers
 *   customer:my                                                                UC1.2 own details, vehicles, alerts
 *   customer:myvehicle VKA8821                                                 UC1.2 service history, mileage, expiry
 * Staff
 *   customer:alerts                                                            UC1.3
 *   customer:renew VKA8821 ROAD_TAX 2027-12-31                                 UC1.3
 *   customer:mileage VKA8821 50000 2026-12-21 "Oil change" true                UC1.4 last value: serviced or not
 *   customer:list [text]                                                       UC1.5
 *   customer:add Mei Ling mei@example.com 016-7778899                          UC1.5
 *   customer:edit 3 Mei Tan mei@example.com 016-7778899                        UC1.5
 *   customer:delete 3                                                          UC1.5
 *   customer:vehicles [text]                                                   UC1.5
 *   customer:show VKA8821                                                      UC1.5 everything about one vehicle
 *   customer:addvehicle 3 WXY1234 Honda City 2020 MRHGM6660LP000001            UC1.5
 *   customer:editvehicle WXY1234 Honda City 2021 MRHGM6660LP000001             UC1.5
 *   customer:deletevehicle WXY1234                                             UC1.5
 *   customer:transfer VKA8821 1 JPJ-2026-001 2026-12-20                        UC1.6 new owner id, reference, date
 * Admins
 *   customer:accounts                                                          UC1.7
 *   customer:addstaff zul@example.com zul12345 SERVICE_ADVISOR                 UC1.7
 *   customer:disable zul@example.com  /  customer:enable zul@example.com       UC1.7
 * </pre>
 */
@Component(
        service = CustomerCommands.class,
        immediate = true, // keeps the logged-in user between commands
        property = {
                "osgi.command.scope=customer",
                "osgi.command.function=register",
                "osgi.command.function=login",
                "osgi.command.function=logout",
                "osgi.command.function=my",
                "osgi.command.function=myvehicle",
                "osgi.command.function=alerts",
                "osgi.command.function=renew",
                "osgi.command.function=mileage",
                "osgi.command.function=list",
                "osgi.command.function=add",
                "osgi.command.function=edit",
                "osgi.command.function=delete",
                "osgi.command.function=vehicles",
                "osgi.command.function=show",
                "osgi.command.function=addvehicle",
                "osgi.command.function=editvehicle",
                "osgi.command.function=deletevehicle",
                "osgi.command.function=transfer",
                "osgi.command.function=accounts",
                "osgi.command.function=addstaff",
                "osgi.command.function=disable",
                "osgi.command.function=enable"
        })
public class CustomerCommands {

    private final CustomerService customers;
    private final AccountService accounts;

    /** Email of the logged-in user, or null. The shell has one user at a time, so one field is enough. */
    private String user;

    @Activate
    public CustomerCommands(@Reference CustomerService customers, @Reference AccountService accounts) {
        this.customers = customers;
        this.accounts = accounts;
    }

    // ----- UC1.1: register and log in -----

    public void register(String firstName, String lastName, String email, String phone, String password) {
        run(() -> System.out.println("Account created for "
                + accounts.register(firstName, lastName, email, phone, password).email() + ". You can log in now."));
    }

    public void login(String email, String password) {
        Optional<Account> account = accounts.login(email, password);
        user = account.map(Account::email).orElse(null);
        System.out.println(account.map(a -> "Logged in as " + a.email() + " (" + a.role() + ")")
                .orElse("Wrong email or password, or the account is disabled."));
    }

    public void logout() {
        user = null;
        System.out.println("Logged out.");
    }

    // ----- UC1.2: customer portal, always for the customer behind the login -----

    public void my() {
        asCustomer(me -> {
            System.out.println(me.fullName() + ", " + me.email() + ", " + me.phone());
            List<Vehicle> mine = customers.vehiclesOf(me.id());
            System.out.println(mine.isEmpty() ? "No vehicles yet." : "Vehicles:");
            mine.forEach(CustomerCommands::print);
            printAlerts(customers.expiryAlerts(mine));
        });
    }

    public void myvehicle(String plate) {
        asCustomer(me -> {
            // someone else's vehicle looks the same as one that does not exist
            Vehicle vehicle = customers.vehiclesOf(me.id()).stream()
                    .filter(v -> v.plate().equalsIgnoreCase(plate.strip())).findFirst()
                    .orElseThrow(() -> new CustomerException("No vehicle " + plate.strip().toUpperCase(Locale.ROOT)));
            print(vehicle);
            printRecords(vehicle);
        });
    }

    // ----- UC1.3: road tax and insurance -----

    public void alerts() {
        asStaff(staff -> printAlerts(customers.expiryAlerts(customers.searchVehicles(""))));
    }

    public void renew(String plate, String document, String newExpiry) {
        asStaff(staff -> {
            VehicleDocument type = parse(VehicleDocument.class, document);
            Vehicle v = customers.renewDocument(plate, type, date(newExpiry));
            System.out.println(type + " of " + v.plate() + " renewed until " + newExpiry);
        });
    }

    // ----- UC1.4: mileage and next service -----

    public void mileage(String plate, int km, String date, String note, boolean serviced) {
        asStaff(staff -> {
            customers.addMileage(plate, km, date(date), note, serviced);
            System.out.println("Mileage recorded.");
            printPrediction(plate);
        });
    }

    // ----- UC1.5: customers and vehicles -----

    public void list() {
        list("");
    }

    public void list(String text) {
        asStaff(staff -> {
            System.out.printf("%4s  %-24s %-28s %s%n", "ID", "NAME", "EMAIL", "PHONE");
            customers.searchCustomers(text).forEach(c ->
                    System.out.printf("%4d  %-24s %-28s %s%n", c.id(), c.fullName(), c.email(), c.phone()));
        });
    }

    public void add(String firstName, String lastName, String email, String phone) {
        asStaff(staff -> System.out.println("Customer "
                + customers.addCustomer(firstName, lastName, email, phone).id() + " added"));
    }

    public void edit(long id, String firstName, String lastName, String email, String phone) {
        asStaff(staff -> {
            customers.updateCustomer(id, firstName, lastName, email, phone);
            System.out.println("Customer " + id + " updated");
        });
    }

    public void delete(long id) {
        asStaff(staff -> {
            if (accounts.listAccounts().stream().anyMatch(a -> Long.valueOf(id).equals(a.customerId()))) {
                throw new CustomerException("Customer " + id + " has an account, so the record is kept");
            }
            customers.deleteCustomer(id);
            System.out.println("Customer " + id + " deleted");
        });
    }

    public void vehicles() {
        vehicles("");
    }

    public void vehicles(String text) {
        asStaff(staff -> customers.searchVehicles(text).forEach(CustomerCommands::print));
    }

    public void show(String plate) {
        asStaff(staff -> {
            Vehicle v = customers.getVehicle(plate);
            print(v);
            System.out.println("Owner: " + customers.getCustomer(v.ownerId()).fullName() + " (customer " + v.ownerId() + ")");
            printRecords(v);
            List<OwnershipTransfer> history = customers.ownershipHistory(plate);
            System.out.println(history.isEmpty() ? "No owner changes." : "Owner changes:");
            history.forEach(t -> System.out.printf("  %s  %s -> %s, ref %s, by %s%s%n", t.date(), t.fromOwner(),
                    t.toOwner(), t.jpjReference(), t.recordedBy(), t.workOrdersChecked() ? "" : " (work orders not checked)"));
        });
    }

    public void addvehicle(long ownerId, String plate, String make, String model, int year, String vin) {
        asStaff(staff -> System.out.println("Vehicle "
                + customers.addVehicle(ownerId, plate, make, model, year, vin).plate() + " added"));
    }

    public void editvehicle(String plate, String make, String model, int year, String vin) {
        asStaff(staff -> System.out.println("Vehicle "
                + customers.updateVehicle(plate, make, model, year, vin).plate() + " updated"));
    }

    public void deletevehicle(String plate) {
        asStaff(staff -> {
            customers.deleteVehicle(plate);
            System.out.println("Vehicle " + plate.toUpperCase(Locale.ROOT) + " deleted");
        });
    }

    // ----- UC1.6: update owner after a JPJ transfer -----

    public void transfer(String plate, long newOwnerId, String jpjReference, String date) {
        asStaff(staff -> {
            OwnershipTransfer t = customers.transferOwner(plate, newOwnerId, jpjReference, date(date), staff.email());
            System.out.println(t.plate() + " now belongs to " + t.toOwner() + " (was " + t.fromOwner() + ")");
            if (!t.workOrdersChecked()) {
                System.out.println("Note: no work order service is running, so open work orders were not checked.");
            }
        });
    }

    // ----- UC1.7: accounts -----

    public void accounts() {
        asAdmin(admin -> accounts.listAccounts().forEach(a ->
                System.out.printf("  %-28s %-16s %s%n", a.email(), a.role(), a.enabled() ? "enabled" : "DISABLED")));
    }

    public void addstaff(String email, String password, String role) {
        asAdmin(admin -> {
            Account a = accounts.createStaff(email, password, parse(Role.class, role));
            System.out.println(a.role() + " account created for " + a.email());
        });
    }

    public void disable(String email) {
        asAdmin(admin -> System.out.println(accounts.setEnabled(email, false, admin.email()).email() + " is disabled"));
    }

    public void enable(String email) {
        asAdmin(admin -> System.out.println(accounts.setEnabled(email, true, admin.email()).email() + " is enabled"));
    }

    // ----- output -----

    private static void print(Vehicle v) {
        System.out.printf("  %-10s %s %s %d, VIN %s%n", v.plate(), v.make(), v.model(), v.year(), v.vin());
    }

    private static void printAlerts(List<DocumentExpiry> alerts) {
        if (alerts.isEmpty()) {
            System.out.println("No road tax or insurance needs renewing in the next 30 days.");
            return;
        }
        System.out.println("Needs renewing:");
        alerts.forEach(a -> System.out.printf("  %-10s %-10s %s  %s%n", a.plate(), a.document(), a.expiry(), a.status()));
    }

    private void printRecords(Vehicle v) {
        customers.documentsOf(v.plate()).forEach(d -> System.out.printf("  %-10s %s  %s%n", d.document(),
                d.expiry() == null ? "-" : d.expiry(), d.status()));
        List<MileageReading> log = customers.mileageLog(v.plate());
        System.out.println(log.isEmpty() ? "No mileage readings yet." : "Mileage log:");
        log.forEach(r -> System.out.printf("  %s  %,9d km%s  %s%n", r.date(), r.km(), r.serviced() ? "  SERVICED" : "", r.note()));
        printPrediction(v.plate());
        Optional<List<ServiceRecord>> history = customers.serviceHistory(v.plate());
        if (history.isEmpty()) {
            System.out.println("Service history is not available: no work order service is running.");
        } else {
            System.out.println(history.get().isEmpty() ? "No service history yet." : "Service history:");
            history.get().forEach(s -> System.out.printf("  %s  %s  %s  %s%n", s.date(), s.workOrderNumber(), s.status(), s.description()));
        }
    }

    private void printPrediction(String plate) {
        ServicePrediction p = customers.predictNextService(plate);
        System.out.println("Next service: " + p.dueDate()
                + (p.dueKm() == null ? "" : String.format(" or %,d km", p.dueKm()))
                + (p.byMileage() ? String.format(" (by mileage, %.0f km a day)", p.kmPerDay()) : " (by time)")
                + (p.dueDate().isBefore(LocalDate.now()) ? " OVERDUE" : ""));
    }

    // ----- access rules and errors -----

    private void asStaff(Consumer<Account> action) {
        run(() -> action.accept(require(Role::isStaff)));
    }

    private void asAdmin(Consumer<Account> action) {
        run(() -> action.accept(require(role -> role == Role.ADMIN)));
    }

    private void asCustomer(Consumer<Customer> action) {
        run(() -> action.accept(customers.getCustomer(require(role -> role == Role.CUSTOMER).customerId())));
    }

    /** Looks the account up each time, so disabling it takes effect at once. */
    private Account require(Predicate<Role> allowed) {
        Account account = Optional.ofNullable(user).flatMap(accounts::findAccount).filter(Account::enabled)
                .orElseThrow(() -> new CustomerException("Log in first: customer:login <email> <password>"));
        if (!allowed.test(account.role())) {
            throw new CustomerException("Your role (" + account.role() + ") cannot use this command");
        }
        return account;
    }

    private static LocalDate date(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new CustomerException("Write the date as yyyy-mm-dd, for example 2026-12-31");
        }
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String text) {
        try {
            return Enum.valueOf(type, text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new CustomerException(text + " is not one of " + List.of(type.getEnumConstants()));
        }
    }

    private static void run(Runnable action) {
        try {
            action.run();
        } catch (CustomerException e) {
            System.out.println("Refused: " + e.getMessage());
        }
    }
}
