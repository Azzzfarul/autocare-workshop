package rs.milutinovic.carservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI carServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Car Service Workshop API")
                .description("REST API for a car service workshop: customers, vehicles, a service "
                        + "catalog, work orders with a mechanic-assignment and status workflow, and invoicing.")
                .version("v1")
                .contact(new Contact()
                        .name("Uroš Milutinović")
                        .url("https://github.com/umilutinovic25-hash/carservice-api")));
    }
}
