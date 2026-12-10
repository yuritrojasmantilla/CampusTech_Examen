package cp.campus.campusTechHub.dto;

import cp.campus.campusTechHub.entity.WorkshopStatus;

import java.time.LocalDateTime;

public record WorkshopResponse(
        Long id,
        String title,
        String description,
        String mentor,
        String category,
        LocalDateTime dateTime,
        Integer maxCapacity,
        WorkshopStatus status,
        Integer occupiedSeats,
        Integer availableSeats
){

}
