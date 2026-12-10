package cp.campus.campusTechHub.dto;

import jakarta.validation.constraints.NotNull;

public record AttendanceRequest(
        @NotNull
        Boolean attended
) {
}
