package cp.campus.campusTechHub.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record WorkshopRequest(
        @NotBlank
        @Size(max = 150)
        String title,

        @NotBlank
        @Size(max=2000)
        String description,

        @NotBlank
        @Size(max=150)
        String mentor,

        @NotBlank
        @Size(max=150)
        String category,

        @NotNull
        @Future
        LocalDateTime dateTime,

        @NotNull
        @Positive
        @Max(500)
        Integer maxCapacity
) {
}
