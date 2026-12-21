package rs.milutinovic.carservice.account;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.account.dto.RegistrationRequest;
import rs.milutinovic.carservice.account.dto.StaffAccountRequest;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.customer.CustomerService;
import rs.milutinovic.carservice.customer.dto.CustomerRequest;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Creates logins and decides who may use them.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserAccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    /** Signs a customer up. Someone the workshop already has on file is linked to that record, not added twice. */
    @Transactional
    public UserAccount register(RegistrationRequest request) {
        requireEmailWithoutAccount(request.email());
        Customer customer = customerRepository.findByEmailIgnoreCase(request.email())
                .map(existing -> claim(existing, request.phone()))
                .orElseGet(() -> customerService.create(new CustomerRequest(request.firstName(), request.lastName(),
                        request.email(), request.phone(), request.address())));
        return save(request.email(), request.password(), Role.CUSTOMER, customer);
    }

    @Transactional
    public UserAccount createStaff(StaffAccountRequest request) {
        if (request.role() == Role.CUSTOMER) {
            throw new InvalidStateException("Customers register themselves");
        }
        requireEmailWithoutAccount(request.email());
        return save(request.email(), request.password(), request.role(), null);
    }

    /** Disabling also ends the sessions that account has open, so it takes effect at once. */
    @Transactional
    public UserAccount setEnabled(Long accountId, boolean enabled, String adminEmail) {
        UserAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));
        if (!enabled && account.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new InvalidStateException("You cannot disable your own account");
        }
        account.setEnabled(enabled);
        if (!enabled) {
            sessionRegistry.getAllPrincipals().stream()
                    .filter(p -> p instanceof UserDetails user && user.getUsername().equalsIgnoreCase(account.getEmail()))
                    .flatMap(p -> sessionRegistry.getAllSessions(p, false).stream())
                    .forEach(SessionInformation::expireNow);
        }
        return account;
    }

    public List<UserAccount> list() {
        return accountRepository.findAll(Sort.by("role", "email"));
    }

    /** The customer behind a login. This is how the portal knows whose data to show. */
    public Customer customerOf(String email) {
        return accountRepository.findByEmailIgnoreCase(email)
                .map(UserAccount::getCustomer)
                .orElseThrow(() -> new ResourceNotFoundException("No customer is linked to this login"));
    }

    /** Emails are not verified, so the phone number on file has to match before we hand over a customer's record. */
    private Customer claim(Customer existing, String phone) {
        if (accountRepository.existsByCustomerId(existing.getId())) {
            throw new DuplicateResourceException("This customer already has an account");
        }
        String given = comparablePhone(phone);
        if (given.isEmpty() || !given.equals(comparablePhone(existing.getPhone()))) {
            throw new InvalidStateException("We already know this email, but with a different phone number. "
                    + "Use the number you gave the workshop, or ask us to update it");
        }
        return existing;
    }

    /** "+60 12-345 6789", "0060123456789" and "012-3456789" are the same number. */
    private static String comparablePhone(String phone) {
        return phone.replaceAll("\\D", "").replaceFirst("^(0060|60|0)", "");
    }

    private void requireEmailWithoutAccount(String email) {
        if (accountRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new DuplicateResourceException("An account with email " + email + " already exists");
        }
    }

    private UserAccount save(String email, String password, Role role, Customer customer) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidStateException("This password is too long");
        }
        return accountRepository.save(UserAccount.builder()
                .email(email).passwordHash(passwordEncoder.encode(password)).role(role).customer(customer).build());
    }
}
