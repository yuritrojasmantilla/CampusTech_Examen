package cp.campus.campusTechHub.dto;

import cp.campus.campusTechHub.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserRequest (
        @NotBlank @Size (max = 100)
        String name,

        @Email @NotBlank @Size (max = 150)
        String email,

        @NotBlank @Size(min = 8,max = 72) //El 72 es el máximo que BCrypt, el encriptador, puede usar.
        String password,

        @NotNull
        Role role
){
}
