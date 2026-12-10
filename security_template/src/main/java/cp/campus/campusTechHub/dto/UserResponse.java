package cp.campus.campusTechHub.dto;

import cp.campus.campusTechHub.entity.Role;

public record UserResponse(Long id, String name, String email, Role role) {
}
