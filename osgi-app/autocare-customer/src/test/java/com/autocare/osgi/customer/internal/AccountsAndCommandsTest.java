package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.Account;
import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Logins, roles, and what each role can do in the shell. */
class AccountsAndCommandsTest {

    private CustomerServiceImpl customers;
    private AccountServiceImpl accounts;
    private CustomerCommands shell;

    @BeforeEach
    void setUp() {
        customers = new CustomerServiceImpl();
        customers.activate();
        accounts = new AccountServiceImpl(customers);
        shell = new CustomerCommands(customers, accounts);
    }

    // ----- UC1.1 -----

    @Test
    void register_newCustomer_canLogIn() {
        Account siti = accounts.register("Siti", "Aminah", "siti@example.com", "013-2223344", "siti12345");
        assertEquals("Siti Aminah", customers.getCustomer(siti.customerId()).fullName());
        assertTrue(accounts.login("SITI@example.com", "siti12345").isPresent());
        assertTrue(accounts.login("siti@example.com", "wrong").isEmpty());
        assertTrue(accounts.login("nobody@example.com", "siti12345").isEmpty());
    }

    @Test
    void register_existingCustomer_isLinkedOnlyWhenThePhoneMatches() {
        refused("different phone", () -> accounts.register("X", "Y", "insyirah@example.com", "011-0000000", "password1"));
        Account linked = accounts.register("X", "Y", "insyirah@example.com", "0060 12-345 6789", "password1");
        assertEquals(1, linked.customerId());
        assertEquals("Nur Insyirah", customers.getCustomer(1).fullName()); // the record on file is kept
    }

    @Test
    void register_refusesUsedEmailAndShortPassword() {
        refused("already exists", () -> accounts.register("A", "B", "ahmad@example.com", "019-8765432", "password1"));
        refused("at least 8", () -> accounts.register("A", "B", "new@example.com", "1", "short"));
        assertTrue(customers.findCustomerByEmail("new@example.com").isEmpty());
    }

    @Test
    void passwords_areSaltedAndHashed() {
        String hash = PasswordHasher.hash("customer123");
        assertFalse(hash.contains("customer123"));
        assertNotEquals(hash, PasswordHasher.hash("customer123"));
        assertTrue(PasswordHasher.matches("customer123", hash));
        assertFalse(PasswordHasher.matches("customer124", hash));
    }

    // ----- UC1.7 -----

    @Test
    void staffAccounts_canBeCreatedAndDisabled_butNotYourOwn() {
        refused("register themselves", () -> accounts.createStaff("c@example.com", "password1", Role.CUSTOMER));
        accounts.createStaff("zul@example.com", "zul12345", Role.SERVICE_ADVISOR);
        accounts.setEnabled("zul@example.com", false, "admin@example.com");
        assertTrue(accounts.login("zul@example.com", "zul12345").isEmpty());
        accounts.setEnabled("zul@example.com", true, "admin@example.com");
        assertTrue(accounts.login("zul@example.com", "zul12345").isPresent());
        refused("your own", () -> accounts.setEnabled("ADMIN@example.com", false, "admin@example.com"));
    }

    // ----- who may use which command -----

    @Test
    void commands_checkTheRole() {
        assertTrue(output(shell::list).contains("Log in first"));

        shell.login("ahmad@example.com", "customer123");
        assertTrue(output(shell::list).contains("cannot use this command"));
        assertTrue(output(shell::accounts).contains("cannot use this command"));

        shell.login("advisor@example.com", "advisor123");
        assertTrue(output(shell::list).contains("Ahmad Zulkifli"));
        assertTrue(output(shell::accounts).contains("cannot use this command"));

        shell.login("admin@example.com", "admin123");
        assertTrue(output(shell::accounts).contains("advisor@example.com"));
        shell.logout();
        assertTrue(output(shell::accounts).contains("Log in first"));
    }

    @Test
    void portal_showsOnlyOwnVehicles() {
        shell.login("ahmad@example.com", "customer123");
        String my = output(shell::my);
        assertTrue(my.contains("VKA8821") && !my.contains("SAG2113"), my);
        assertTrue(output(() -> shell.myvehicle("vka8821")).contains("Mileage log"));
        assertTrue(output(() -> shell.myvehicle("SAG2113")).contains("No vehicle SAG2113"));
    }

    @Test
    void disablingAnAccount_endsItsSession() {
        shell.login("advisor@example.com", "advisor123");
        accounts.setEnabled("advisor@example.com", false, "admin@example.com");
        assertTrue(output(shell::list).contains("Log in first"));
    }

    @Test
    void badInput_isRefusedWithAMessage() {
        shell.login("advisor@example.com", "advisor123");
        assertTrue(output(() -> shell.renew("VKA8821", "PASSPORT", "2027-01-01")).contains("not one of"));
        assertTrue(output(() -> shell.renew("VKA8821", "road_tax", "31/12/2027")).contains("yyyy-mm-dd"));
        assertTrue(output(() -> shell.delete(2)).contains("has an account"));
    }

    @Test
    void upperAndLowerCase_doNotDependOnTheComputersLanguage() {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr")); // Turkish turns "i" into a dotted capital
        try {
            shell.login("ADMIN@example.com", "admin123");
            assertTrue(output(() -> shell.renew("VKA8821", "insurance", "2099-12-31")).contains("renewed until"));
            assertEquals("VIP1234", customers.addVehicle(1, "vip1234", "Honda", "City", 2020, "MRHGM6660LP000001").plate());
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void disable_refusesTheAdminsOwnAccount() {
        shell.login("admin@example.com", "admin123");
        assertTrue(output(() -> shell.disable("admin@example.com")).contains("cannot disable your own account"));
        assertTrue(output(shell::accounts).contains("admin@example.com"));
    }

    private static String output(Runnable command) {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true));
        try {
            command.run();
        } finally {
            System.setOut(original);
        }
        return captured.toString();
    }

    private static void refused(String reason, Executable action) {
        String message = assertThrows(CustomerException.class, action).getMessage();
        assertTrue(message.contains(reason), message);
    }
}
