package rs.milutinovic.carservice.account;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;

/**
 * Demo logins, one per role, only when there are no accounts yet. Runs on ApplicationReadyEvent because
 * AppointmentDataSeeder only adds its demo customers when the customer table is still empty.
 */
@Component
@RequiredArgsConstructor
public class AccountDataSeeder {

    private static final String DEMO_CUSTOMER_EMAIL = "ahmad@example.com";

    private final UserAccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @org.springframework.core.annotation.Order(0)
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        if (accountRepository.count() > 0) {
            return;
        }
        // shortcut: well-known demo passwords, remove this seeder before any real deployment
        account("admin@example.com", "admin123", Role.ADMIN, null);
        account("advisor@example.com", "advisor123", Role.SERVICE_ADVISOR, null);

        Customer customer = customerRepository.findByEmailIgnoreCase(DEMO_CUSTOMER_EMAIL)
                .orElseGet(() -> customerRepository.save(Customer.builder()
                        .firstName("Ahmad").lastName("Zulkifli").email(DEMO_CUSTOMER_EMAIL)
                        .phone("019-8765432").address("Petaling Jaya").build()));
        account(DEMO_CUSTOMER_EMAIL, "customer123", Role.CUSTOMER, customer);
    }

    private void account(String email, String password, Role role, Customer customer) {
        accountRepository.save(UserAccount.builder()
                .email(email).passwordHash(passwordEncoder.encode(password)).role(role).customer(customer).build());
    }
}
