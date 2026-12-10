package cp.campus.campusTechHub.dto;

import cp.campus.campusTechHub.entity.WorkshopStatus;
import jakarta.validation.constraints.NotNull;

public record WorkshopStatusRequest(
        @NotNull
        WorkshopStatus status
) {

}
