package rs.milutinovic.carservice.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Smoke tests for the web UI skeleton: the home page and every module page must load.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class WebPagesTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homePageListsAllFiveModules() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AutoCare Workshop")))
                .andExpect(content().string(containsString("Customer &amp; Vehicle Management")))
                .andExpect(content().string(containsString("Billing, Payment &amp; Reports")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/customers", "/appointments", "/work-orders", "/inventory", "/billing"})
    void everyModulePageLoads(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/login", "/register", "/customers", "/vehicles", "/vehicles/alerts", "/admin/accounts", "/appointments", "/work-orders", "/inventory", "/billing"})
    void pagesShowNoAssignmentWording(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(content().string(not(matchesPattern("(?s).*(WIF3006|Group 10|Module \\d|Owner:|being built by).*"))));
    }
}
