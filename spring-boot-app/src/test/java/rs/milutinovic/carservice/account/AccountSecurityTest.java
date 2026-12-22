package rs.milutinovic.carservice.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Module 1, login and roles: the demo accounts, who may open which page, and CSRF protection.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserAccountRepository accountRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    // ---------- Login and logout ----------

    @ParameterizedTest
    @CsvSource({
            "admin@example.com,   admin123,    ADMIN",
            "advisor@example.com, advisor123,  SERVICE_ADVISOR",
            "ahmad@example.com,   customer123, CUSTOMER",
            "ADMIN@Example.com,   admin123,    ADMIN"})
    void login_withCorrectPassword_givesTheAccountsRole(String email, String password, String role) throws Exception {
        mockMvc.perform(formLogin().user(email).password(password))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withRoles(role));
    }

    @ParameterizedTest
    @CsvSource({"admin@example.com, wrong-password", "nobody@example.com, admin123"})
    void login_withWrongDetails_isRejected(String email, String password) throws Exception {
        mockMvc.perform(formLogin().user(email).password(password))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void login_toDisabledAccount_isRejected() throws Exception {
        accountRepository.saveAndFlush(UserAccount.builder().email("left@example.com")
                .passwordHash(passwordEncoder.encode("password1")).role(Role.SERVICE_ADVISOR).enabled(false).build());

        mockMvc.perform(formLogin().user("left@example.com").password("password1"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void logout_endsTheSession() throws Exception {
        mockMvc.perform(logout())
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }

    @Test
    void demoAccounts_storeHashes_andCustomerOwnsADemoVehicle() {
        assertThat(accountRepository.findAll()).allMatch(a -> a.getPasswordHash().startsWith("$2"));
        UserAccount customer = accountRepository.findByEmailIgnoreCase("ahmad@example.com").orElseThrow();
        assertThat(vehicleRepository.existsByCustomerId(customer.getCustomer().getId())).isTrue();
    }

    // ---------- Who may open which page ----------

    @ParameterizedTest
    @ValueSource(strings = {"/", "/customers", "/appointments", "/work-orders", "/inventory", "/billing", "/my",
            "/admin/accounts", "/some-new-page"})
    void pages_withoutLogin_redirectToLogin(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest
    @CsvSource({
            "ADMIN,           /customers,      200",
            "ADMIN,           /my,             403",
            "ADMIN,           /admin/accounts, 200",
            "ADMIN,           /some-new-page,  404",
            "SERVICE_ADVISOR, /customers,      200",
            "SERVICE_ADVISOR, /appointments,   200",
            "SERVICE_ADVISOR, /work-orders,    200",
            "SERVICE_ADVISOR, /inventory,      200",
            "SERVICE_ADVISOR, /billing,        200",
            "SERVICE_ADVISOR, /admin/accounts, 403",
            "SERVICE_ADVISOR, /my,             403",
            "CUSTOMER,        /my,             200",
            "CUSTOMER,        /customers,      403",
            "CUSTOMER,        /appointments,   403",
            "CUSTOMER,        /work-orders,    403",
            "CUSTOMER,        /inventory,      403",
            "CUSTOMER,        /billing,        403",
            "CUSTOMER,        /admin/accounts, 403",
            "CUSTOMER,        /some-new-page,  403"})
    void eachRole_opensOnlyItsOwnPages(String role, String path, int expectedStatus) throws Exception {
        mockMvc.perform(get(path).with(user("ahmad@example.com").roles(role)))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void home_sendsCustomersToTheirPortal() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/my"));
    }

    @Test
    void navbar_showsOnlyLinksTheRoleMayUse() throws Exception {
        mockMvc.perform(get("/customers").with(user("staff@example.com").roles("SERVICE_ADVISOR")))
                .andExpect(content().string(containsString("staff@example.com")))
                .andExpect(content().string(containsString("Service advisor")))
                .andExpect(content().string(containsString("href=\"/inventory\"")));
        mockMvc.perform(get("/my").with(user("ahmad@example.com").roles("CUSTOMER")))
                .andExpect(content().string(containsString("href=\"/my\"")))
                .andExpect(content().string(not(containsString("href=\"/inventory\""))));
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Log out"))))
                .andExpect(content().string(not(containsString("href=\"/inventory\""))));
    }

    // ---------- Open on purpose ----------

    @ParameterizedTest
    @ValueSource(strings = {"/login", "/register", "/css/app.css", "/api/customers", "/v3/api-docs", "/swagger-ui/index.html",
            "/actuator/health"})
    void openPaths_needNoLogin(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    void swaggerLink_needsNoLogin() throws Exception {
        mockMvc.perform(get("/swagger-ui.html")).andExpect(redirectedUrl("/swagger-ui/index.html"));
    }

    @Test
    void api_acceptsPostsWithoutLoginOrCsrfToken() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Open", "lastName": "Api", "email": "open-api@example.com", "phone": "012-1112222"}
                        """))
                .andExpect(status().isCreated());
    }

    // ---------- CSRF ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void webForm_withoutCsrfToken_isRejected() throws Exception {
        mockMvc.perform(post("/appointments/walk-ins")).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/appointments/book", "/appointments/walk-ins"})
    @WithMockUser(roles = "ADMIN")
    void appointmentForms_containACsrfToken(String action) throws Exception {
        mockMvc.perform(get("/appointments"))
                .andExpect(content().string(matchesPattern(
                        "(?s).*<form[^>]*action=\"" + action + "\"[^>]*><input type=\"hidden\" name=\"_csrf\".*")));
    }
}
