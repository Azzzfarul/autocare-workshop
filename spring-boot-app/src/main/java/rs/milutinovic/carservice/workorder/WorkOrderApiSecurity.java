package rs.milutinovic.carservice.workorder;

import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Restrict only Module 3's API, preserving the other modules' existing security configuration. */
@Configuration
public class WorkOrderApiSecurity {
    @Bean @Order(1)
    SecurityFilterChain workOrderApi(HttpSecurity http) throws Exception {
        return http.securityMatcher("/api/work-orders", "/api/work-orders/**")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET,"/api/work-orders/*").authenticated()
                .requestMatchers(HttpMethod.POST,"/api/work-orders/*/approval").hasRole("CUSTOMER")
                .anyRequest().hasAnyRole("ADMIN","SERVICE_ADVISOR"))
            .httpBasic(Customizer.withDefaults()).build();
    }
}
