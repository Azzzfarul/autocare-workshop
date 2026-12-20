package rs.milutinovic.carservice.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A customer signing up for the portal. */
public record RegistrationRequest(
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(max = 30) String phone,
        @Size(max = 200) String address,
        @NotBlank @Size(min = 8, max = 72) String password
) {
}
