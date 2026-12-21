package rs.milutinovic.carservice.customer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Module 1 staff pages: customers, vehicles, owner update, renewals and mileage, using the demo data.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username = "advisor@example.com", roles = "SERVICE_ADVISOR")
class CustomerVehiclePagesTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private VehicleRepository vehicleRepository;

    private Vehicle vehicle(String plate) {
        return vehicleRepository.findByLicensePlateIgnoreCase(plate).orElseThrow();
    }

    private Customer customer(String email) {
        return customerRepository.findByEmailIgnoreCase(email).orElseThrow();
    }

    // ---------- Customers ----------

    @ParameterizedTest
    @ValueSource(strings = {"ahmad zul", "AHMAD@example", "8765432", "vka88"})
    void customerSearch_matchesNameEmailPhoneAndPlate(String text) throws Exception {
        mockMvc.perform(get("/customers").param("q", text)).andExpect(status().isOk())
                .andExpect(content().string(containsString("ahmad@example.com")))
                .andExpect(content().string(not(containsString("insyirah@example.com"))));
    }

    @Test
    void customer_isCreatedEditedAndDeleted() throws Exception {
        mockMvc.perform(get("/customers/new")).andExpect(status().isOk());
        mockMvc.perform(post("/customers").with(csrf()).param("firstName", "Lim").param("lastName", "Wei")
                .param("email", "lim@example.com").param("phone", "016-2223333")).andExpect(status().is3xxRedirection());
        Long id = customer("lim@example.com").getId();

        mockMvc.perform(get("/customers/{id}/edit", id)).andExpect(content().string(containsString("value=\"Lim\"")));
        mockMvc.perform(post("/customers/{id}", id).with(csrf()).param("firstName", "Lim").param("lastName", "Wei Jie")
                .param("email", "lim@example.com").param("phone", "016-2223333")).andExpect(redirectedUrl("/customers/" + id));
        mockMvc.perform(get("/customers/{id}", id)).andExpect(content().string(containsString("Lim Wei Jie")));

        mockMvc.perform(post("/customers/{id}/delete", id).with(csrf())).andExpect(redirectedUrl("/customers"));
        assertThat(customerRepository.findById(id)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"ahmad@example.com, already exists", "'', must not be blank"})
    void customerForm_withABadEmail_isShownAgainWithTheReason(String email, String message) throws Exception {
        mockMvc.perform(post("/customers").with(csrf()).param("firstName", "Lim").param("lastName", "Wei")
                        .param("email", email).param("phone", "016-2223333"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(message)))
                .andExpect(content().string(containsString("value=\"Lim\"")));
    }

    @Test
    void customerWithVehicles_cannotBeDeleted() throws Exception {
        Long id = customer("ahmad@example.com").getId();
        mockMvc.perform(post("/customers/{id}/delete", id).with(csrf())).andExpect(redirectedUrl("/customers/" + id))
                .andExpect(flash().attribute("errorMessage", containsString("still have vehicles")));
    }

    // ---------- Vehicles ----------

    @ParameterizedTest
    @ValueSource(strings = {"vka", "PM98765", "perodua my", "ahmad zul"})
    void vehicleSearch_matchesPlateVinModelAndOwner(String text) throws Exception {
        mockMvc.perform(get("/vehicles").param("q", text)).andExpect(status().isOk())
                .andExpect(content().string(containsString("VKA8821")))
                .andExpect(content().string(not(containsString("SAG2113"))));
    }

    @Test
    void vehicle_isCreatedAndEdited() throws Exception {
        String owner = customer("ahmad@example.com").getId().toString();
        mockMvc.perform(get("/vehicles/new").param("customerId", owner)).andExpect(status().isOk());
        mockMvc.perform(post("/vehicles").with(csrf()).param("customerId", owner).param("make", "Honda").param("model", "City")
                .param("year", "2021").param("vin", "TESTPAGE000000001").param("licensePlate", "TST2002"))
                .andExpect(status().is3xxRedirection());
        Long id = vehicle("TST2002").getId();

        mockMvc.perform(get("/vehicles/{id}/edit", id)).andExpect(content().string(containsString("value=\"2021\"")));
        mockMvc.perform(post("/vehicles/{id}", id).with(csrf()).param("customerId", owner).param("make", "Honda").param("model", "Jazz")
                .param("year", "2021").param("vin", "TESTPAGE000000001").param("licensePlate", "TST2002"))
                .andExpect(redirectedUrl("/vehicles/" + id));
        assertThat(vehicle("TST2002").getModel()).isEqualTo("Jazz");
    }

    @ParameterizedTest
    @CsvSource({"2021, VKA8821, already exists", "abc, TST2002, Failed to convert", "2021, a b, must be 4-15 uppercase"})
    void vehicleForm_withBadValues_isShownAgainWithTheReason(String year, String plate, String message) throws Exception {
        mockMvc.perform(post("/vehicles").with(csrf()).param("customerId", customer("ahmad@example.com").getId().toString())
                        .param("make", "Honda").param("model", "City").param("year", year)
                        .param("vin", "TESTPAGE000000001").param("licensePlate", plate))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(message)))
                .andExpect(content().string(containsString("value=\"Honda\"")));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // the database only refuses when the delete is committed
    void vehicleWithRecords_cannotBeDeleted() throws Exception {
        Long id = vehicle("VKA8821").getId();
        mockMvc.perform(post("/vehicles/{id}/delete", id).with(csrf())).andExpect(redirectedUrl("/vehicles/" + id))
                .andExpect(flash().attribute("errorMessage", containsString("something still depends on it")));
        assertThat(vehicleRepository.findById(id)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/customers/999999", "/vehicles/999999"})
    void unknownRecord_isNotFound(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
    }

    // ---------- Owner update, renewals, mileage ----------

    @Test
    void ownerUpdate_isRecordedWithTheStaffMembersLogin() throws Exception {
        Long id = vehicle("VKA8821").getId();
        Customer buyer = customer("insyirah@example.com");
        mockMvc.perform(post("/vehicles/{id}/transfer", id).with(csrf()).param("newOwnerId", buyer.getId().toString())
                        .param("jpjReference", "JPJ-2026-77").param("transferDate", LocalDate.now().toString()))
                .andExpect(flash().attribute("successMessage", "Owner updated"));

        assertThat(vehicle("VKA8821").getCustomer()).isEqualTo(buyer);
        mockMvc.perform(get("/vehicles/{id}", id))
                .andExpect(content().string(containsString("JPJ-2026-77")))
                .andExpect(content().string(containsString("<td class=\"small\">advisor@example.com</td>")));
    }

    @Test
    void ownerUpdate_ofACarInTheWorkshop_isRefused() throws Exception {
        mockMvc.perform(post("/vehicles/{id}/transfer", vehicle("SAG2113").getId()).with(csrf())
                        .param("newOwnerId", customer("ahmad@example.com").getId().toString())
                        .param("jpjReference", "JPJ-1").param("transferDate", LocalDate.now().toString()))
                .andExpect(flash().attribute("errorMessage", containsString("open work order")));
    }

    @Test
    void renewalWithoutADate_isABadRequest() throws Exception {
        mockMvc.perform(post("/vehicles/{id}/renewals", vehicle("VKA8821").getId()).with(csrf())
                .param("document", "ROAD_TAX").param("newExpiry", "")).andExpect(status().isBadRequest());
    }

    @Test
    void alerts_disappearAfterARenewal() throws Exception {
        mockMvc.perform(get("/vehicles/alerts"))
                .andExpect(content().string(containsString("VKA8821"))).andExpect(content().string(containsString("expired 5 day(s) ago")));
        mockMvc.perform(post("/vehicles/{id}/renewals", vehicle("VKA8821").getId()).with(csrf())
                .param("document", "ROAD_TAX").param("newExpiry", LocalDate.now().plusYears(1).toString()));
        mockMvc.perform(get("/vehicles/alerts")).andExpect(content().string(not(containsString("VKA8821"))));
    }

    @Test
    void mileage_isAdded_andALowerValueIsRefused() throws Exception {
        Long id = vehicle("VKA8821").getId();
        String today = LocalDate.now().toString();
        mockMvc.perform(post("/vehicles/{id}/mileage", id).with(csrf()).param("km", "49000").param("date", today).param("service", "true"))
                .andExpect(flash().attribute("successMessage", "Mileage recorded"));
        mockMvc.perform(post("/vehicles/{id}/mileage", id).with(csrf()).param("km", "100").param("date", today))
                .andExpect(flash().attribute("errorMessage", containsString("cannot be lower")));
        mockMvc.perform(get("/vehicles/{id}", id))
                .andExpect(content().string(containsString("49,000 km"))).andExpect(content().string(containsString("Due at 59,000 km")));
    }
}
