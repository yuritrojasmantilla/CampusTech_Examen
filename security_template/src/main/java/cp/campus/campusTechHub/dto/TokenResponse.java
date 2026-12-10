package cp.campus.campusTechHub.dto;

import cp.campus.campusTechHub.entity.Role;

public record TokenResponse(
        String token,
        String tokenType,
        long expiresIn,
        String email,
        String name,
        Role role
) {
}