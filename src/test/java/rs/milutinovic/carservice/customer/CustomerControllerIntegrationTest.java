package rs.milutinovic.carservice.customer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import rs.milutinovic.carservice.customer.dto.CustomerRequest;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createThenFetchRoundTrips() throws Exception {
        CustomerRequest request = new CustomerRequest("Petar", "Petrovic", "petar@example.com", "+381601234567", null);

        String location = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("petar@example.com"))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Petar"));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        CustomerRequest request = new CustomerRequest("Ana", "Anic", "ana.dup@example.com", "+381601111111", null);

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    void blankFirstNameReturns400WithFieldError() throws Exception {
        CustomerRequest request = new CustomerRequest("", "Petrovic", "blank@example.com", "+381601234567", null);

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("firstName"));
    }

    @Test
    void deletingCustomerWithVehiclesIsRejected() throws Exception {
        CustomerRequest request = new CustomerRequest("Marko", "Markovic", "marko.vehicle@example.com", "+381601112222", null);
        String location = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getHeader("Location");
        Long customerId = Long.valueOf(location.substring(location.lastIndexOf('/') + 1));

        String vehiclePayload = """
                {"customerId": %d, "make": "VW", "model": "Golf", "year": 2018, "vin": "1HGCM82633A123456", "licensePlate": "BG123AB"}
                """.formatted(customerId);
        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehiclePayload))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/customers/" + customerId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("still have vehicles")));
    }
}
