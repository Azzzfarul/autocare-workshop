package rs.milutinovic.carservice.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import rs.milutinovic.carservice.account.Role;

/** An admin creating a login for a colleague. */
public record StaffAccountRequest(
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Role role
) {
}
