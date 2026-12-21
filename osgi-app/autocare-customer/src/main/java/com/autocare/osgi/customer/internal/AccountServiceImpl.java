package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.Account;
import com.autocare.osgi.customer.api.AccountService;
import com.autocare.osgi.customer.api.Customer;
import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.CustomerService;
import com.autocare.osgi.customer.api.Role;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * In-memory logins. Declarative Services passes the {@link CustomerService} to the constructor, so this component
 * only starts once that service is registered. Immediate, so the accounts are kept between commands.
 */
@Component(service = AccountService.class, immediate = true)
public class AccountServiceImpl implements AccountService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final CustomerService customers;
    private final Map<String, Login> logins = new TreeMap<>();

    private record Login(Account account, String passwordHash) {
    }

    @Activate
    public AccountServiceImpl(@Reference CustomerService customers) {
        this.customers = customers;
        DemoData.loadAccounts(this);
    }

    @Override
    public synchronized Account register(String firstName, String lastName, String email, String phone, String password) {
        requireNew(email, password);
        Customer customer = customers.findCustomerByEmail(email)
                .map(existing -> claim(existing, phone))
                .orElseGet(() -> customers.addCustomer(firstName, lastName, email, phone));
        return save(new Account(customer.email(), Role.CUSTOMER, true, customer.id()), PasswordHasher.hash(password));
    }

    @Override
    public synchronized Optional<Account> login(String email, String password) {
        return Optional.ofNullable(logins.get(key(email)))
                .filter(login -> login.account().enabled())
                .filter(login -> PasswordHasher.matches(password, login.passwordHash()))
                .map(Login::account);
    }

    @Override
    public synchronized Optional<Account> findAccount(String email) {
        return Optional.ofNullable(logins.get(key(email))).map(Login::account);
    }

    @Override
    public synchronized Account createStaff(String email, String password, Role role) {
        if (!role.isStaff()) {
            throw new CustomerException("Customers register themselves");
        }
        if (!email.strip().matches("[^@\\s]+@[^@\\s]+")) {
            throw new CustomerException(email + " is not a valid email");
        }
        requireNew(email, password);
        return save(new Account(email.strip(), role, true, null), PasswordHasher.hash(password));
    }

    @Override
    public synchronized Account setEnabled(String email, boolean enabled, String adminEmail) {
        Login login = logins.get(key(email));
        if (login == null) {
            throw new CustomerException("No account " + email);
        }
        if (!enabled && key(email).equals(key(adminEmail))) {
            throw new CustomerException("You cannot disable your own account");
        }
        Account a = login.account();
        return save(new Account(a.email(), a.role(), enabled, a.customerId()), login.passwordHash());
    }

    @Override
    public synchronized List<Account> listAccounts() {
        return logins.values().stream().map(Login::account)
                .sorted(Comparator.comparing(Account::role).thenComparing(Account::email)).toList();
    }

    /** Emails are not verified, so the phone number on file has to match before we hand over a customer's record. */
    private Customer claim(Customer existing, String phone) {
        if (logins.values().stream().anyMatch(l -> Long.valueOf(existing.id()).equals(l.account().customerId()))) {
            throw new CustomerException("This customer already has an account");
        }
        String given = comparablePhone(phone);
        if (given.isEmpty() || !given.equals(comparablePhone(existing.phone()))) {
            throw new CustomerException("We already know this email, but with a different phone number. "
                    + "Use the number you gave the workshop, or ask us to update it");
        }
        return existing;
    }

    /** "+60 12-345 6789", "0060123456789" and "012-3456789" are the same number. */
    private static String comparablePhone(String phone) {
        return phone.replaceAll("\\D", "").replaceFirst("^(0060|60|0)", "");
    }

    private void requireNew(String email, String password) {
        if (logins.containsKey(key(email))) {
            throw new CustomerException("An account with email " + email + " already exists");
        }
        if (password.isBlank() || password.length() < MIN_PASSWORD_LENGTH) {
            throw new CustomerException("The password must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    private Account save(Account account, String passwordHash) {
        logins.put(key(account.email()), new Login(account, passwordHash));
        return account;
    }

    private static String key(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
