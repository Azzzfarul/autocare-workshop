package com.autocare.osgi.customer.api;

import java.util.List;
import java.util.Optional;

/**
 * Logins and roles (UC1.1 and UC1.7). Broken rules throw {@link CustomerException}.
 */
public interface AccountService {

    /** Signs a customer up. Someone already on file is linked to that record if the phone number matches too. */
    Account register(String firstName, String lastName, String email, String phone, String password);

    /** Empty when the email or password is wrong, or the account is disabled. */
    Optional<Account> login(String email, String password);

    Optional<Account> findAccount(String email);

    Account createStaff(String email, String password, Role role);

    /** An admin cannot disable their own account. */
    Account setEnabled(String email, boolean enabled, String adminEmail);

    List<Account> listAccounts();
}
