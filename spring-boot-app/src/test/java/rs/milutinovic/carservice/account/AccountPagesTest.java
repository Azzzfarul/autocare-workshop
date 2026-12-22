package rs.milutinovic.carservice.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Module 1 use cases 1 (registration, staff accounts) and 2 (customer portal).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountPagesTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository accountRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private VehicleRepository vehicleRepository;

    private ResultActions register(String email, String phone, String password) throws Exception {
        return mockMvc.perform(post("/register").with(csrf())
                .param("firstName", "Siti").param("lastName", "Aminah")
                .param("email", email).param("phone", phone).param("password", password));
    }

    private Customer staffCreatedCustomer() {
        return customerRepository.save(Customer.builder().firstName("Siti").lastName("Walk-in")
                .email("siti@example.com").phone("012-3456789").build());
    }

    private Long accountId(String email) {
        return accountRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
    }

    // ---------- Use case 1: registration ----------

    @Test
    void registration_createsCustomerAndAccount_thatCanLogIn() throws Exception {
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        register("new@example.com", "019-1234567", "longenough").andExpect(redirectedUrl("/login?registered"));

        assertThat(accountRepository.findByEmailIgnoreCase("new@example.com").orElseThrow().getCustomer().getFirstName()).isEqualTo("Siti");
        mockMvc.perform(formLogin().user("new@example.com").password("longenough"))
                .andExpect(authenticated().withRoles("CUSTOMER"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"+60 12-345 6789", "0060 12-345 6789", "0123456789"})
    void registration_linksAnExistingCustomer_insteadOfAddingASecondOne(String phone) throws Exception {
        Customer existing = staffCreatedCustomer();
        long before = customerRepository.count();

        register("SITI@example.com", phone, "longenough").andExpect(redirectedUrl("/login?registered"));

        assertThat(customerRepository.count()).isEqualTo(before);
        assertThat(accountRepository.findByCustomerId(existing.getId())).isPresent();
    }

    @Test
    void registration_withSomeoneElsesEmail_needsTheirPhoneNumber() throws Exception {
        Customer existing = staffCreatedCustomer();
        register("siti@example.com", "011-9999999", "longenough")
                .andExpect(status().isOk()).andExpect(content().string(containsString("different phone number")));
        assertThat(accountRepository.existsByCustomerId(existing.getId())).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "ahmad@example.com, longenough, already exists",
            "new@example.com,   short,      size must be between 8 and 72",
            "not-an-email,      longenough, must be a well-formed email address"})
    void registration_showsWhatIsWrong_andNeverThePassword(String email, String password, String message) throws Exception {
        register(email, "012-1111111", password).andExpect(status().isOk())
                .andExpect(content().string(containsString(message)))
                .andExpect(content().string(containsString("value=\"Siti\"")))
                .andExpect(content().string(not(containsString("value=\"" + password))));
    }

    // ---------- Use case 1: staff accounts ----------

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void admin_createsStaff_butNotCustomers() throws Exception {
        mockMvc.perform(post("/admin/accounts").with(csrf()).param("email", "mei@example.com")
                .param("password", "longenough").param("role", "SERVICE_ADVISOR")).andExpect(redirectedUrl("/admin/accounts"));
        assertThat(accountRepository.findByEmailIgnoreCase("mei@example.com").orElseThrow().getRole()).isEqualTo(Role.SERVICE_ADVISOR);

        mockMvc.perform(post("/admin/accounts").with(csrf()).param("email", "x@example.com")
                        .param("password", "longenough").param("role", "CUSTOMER"))
                .andExpect(content().string(containsString("Customers register themselves")));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void admin_disablesOthers_butNotThemselves() throws Exception {
        mockMvc.perform(post("/admin/accounts/{id}/enabled", accountId("advisor@example.com")).with(csrf()).param("enabled", "false"))
                .andExpect(flash().attribute("successMessage", "Account disabled"));
        mockMvc.perform(post("/admin/accounts/{id}/enabled", accountId("admin@example.com")).with(csrf()).param("enabled", "false"))
                .andExpect(flash().attribute("errorMessage", containsString("your own account")));

        assertThat(accountRepository.findByEmailIgnoreCase("advisor@example.com").orElseThrow().isEnabled()).isFalse();
        assertThat(accountRepository.findByEmailIgnoreCase("admin@example.com").orElseThrow().isEnabled()).isTrue();
    }

    @Test
    @WithMockUser(roles = "SERVICE_ADVISOR")
    void advisor_cannotManageAccounts() throws Exception {
        mockMvc.perform(post("/admin/accounts").with(csrf()).param("email", "x@example.com")
                .param("password", "longenough").param("role", "ADMIN")).andExpect(status().isForbidden());
    }

    // ---------- Use case 2: customer portal ----------

    @Test
    @WithMockUser(username = "ahmad@example.com", roles = "CUSTOMER")
    void portal_showsOnlyTheCustomersOwnVehiclesAndAlerts() throws Exception {
        mockMvc.perform(get("/my")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hello, Ahmad")))
                .andExpect(content().string(containsString("Road tax for VKA8821")))
                .andExpect(content().string(not(containsString("SAG2113"))));
    }

    @Test
    @WithMockUser(username = "ahmad@example.com", roles = "CUSTOMER")
    void portal_opensOwnVehicle_butNotSomeoneElses() throws Exception {
        Long own = vehicleRepository.findByLicensePlateIgnoreCase("VKA8821").orElseThrow().getId();
        Long other = vehicleRepository.findByLicensePlateIgnoreCase("SAG2113").orElseThrow().getId();

        mockMvc.perform(get("/my/vehicles/{id}", own)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Predicted from mileage")))
                .andExpect(content().string(containsString("Service history")));
        mockMvc.perform(get("/my/vehicles/{id}", other)).andExpect(status().isNotFound());
        mockMvc.perform(get("/vehicles/{id}", own)).andExpect(status().isForbidden());
    }
}
