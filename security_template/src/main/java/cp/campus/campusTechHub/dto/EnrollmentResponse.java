package cp.campus.campusTechHub.dto;

import cp.campus.campusTechHub.entity.EnrollmentStatus;
import java.time.LocalDateTime;

public record EnrollmentResponse(
        Long id,
        Long userId,
        String userName,
        Long workshopId,
        String workshopTitle,
        LocalDateTime enrolledAt,
        EnrollmentStatus status,
        Boolean attended
) {
}
