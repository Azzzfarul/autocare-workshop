package rs.milutinovic.carservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Who may open which page. The web pages need a login; the REST API, Swagger and the H2 console stay open
 * on purpose, for testing and the demo.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        // /error must be open, or an error on a public page would redirect to the login page
                        .requestMatchers("/login", "/css/**", "/error").permitAll()
                        .requestMatchers("/api/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/h2-console/**", "/actuator/health/**").permitAll()
                        .requestMatchers("/").authenticated()
                        .requestMatchers("/my/**").hasRole("CUSTOMER")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // everything else is staff-only, so a new module page is never open to customers by mistake
                        .anyRequest().hasAnyRole("ADMIN", "SERVICE_ADVISOR"))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**", "/h2-console/**"))
                // the H2 console is built from frames
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                // always go home after login: the page asked for before may belong to another role
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true))
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
