package cp.campus.campusTechHub.service;

import cp.campus.campusTechHub.dto.*;
import cp.campus.campusTechHub.entity.*;
import cp.campus.campusTechHub.exceptions.BusinessRuleException;
import cp.campus.campusTechHub.exceptions.ResourceNotFoundException;
import cp.campus.campusTechHub.repository.EnrollmentRepository;
import cp.campus.campusTechHub.repository.UserRepository;
import cp.campus.campusTechHub.repository.WorkshopRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import java.util.List;

@Service
@Validated
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final WorkshopRepository workshopRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository, UserRepository userRepository, WorkshopRepository workshopRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.workshopRepository = workshopRepository;
    }

    //List a user's enrollment history.
    public List<EnrollmentResponse> listByUser(@NotNull @Positive Long userId) {
        return enrollmentRepository.findByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    //Lists active enrollments for an existing workshop.
    public List<EnrollmentResponse> listActiveByWorkshop(@NotNull @Positive Long workshopId) {
        if (!workshopRepository.existsById(workshopId)) {
            throw new ResourceNotFoundException(
                    "No existe el taller con ID " + workshopId
            );
        }
        return enrollmentRepository.findByWorkshopIdAndStatus(workshopId, EnrollmentStatus.ACTIVE)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    //Check if the user has an enrollment in the workshop with the given status.
    public boolean existsByUserIdAndWorkshopIdAndStatus(@NotNull @Positive Long userId,
                                                        @NotNull @Positive Long workshopId,
                                                        @NotNull EnrollmentStatus status) {
        return enrollmentRepository.existsByUserIdAndWorkshopIdAndStatus(userId, workshopId, status);
    }

    //Loads a workshop or throws a not-found exception.
    private Workshop getWorkshop(Long workshopId) {
        return workshopRepository.findById(workshopId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el taller con ID " + workshopId
                ));
    }

    //Loads a user or throws a not-found exception.
    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el usuario con ID " + userId
        ));
    }

    //Allows enrollment only in scheduled workshops.
    private void validateWorkshopForEnrollment(Workshop workshop) {
        if (workshop.getStatus() != WorkshopStatus.SCHEDULED) {
            throw new BusinessRuleException("Solo puedes inscribirte en talleres programados");
        }
    }

    //Rejects duplicate active enrollments.
    private void validateNoActiveEnrollment(Long userId, Long workshopId) {
        boolean alreadyEnrolled = enrollmentRepository.existsByUserIdAndWorkshopIdAndStatus(
                userId, workshopId, EnrollmentStatus.ACTIVE);

        if (alreadyEnrolled) {
            throw new BusinessRuleException("Ya tienes una inscripción activa en este taller");
        }
    }

    //Rejects enrollment when the workshop is full.
    private void validateAvailableCapacity(Workshop workshop) {
        long activeEnrollments = enrollmentRepository.countByWorkshopIdAndStatus(
                workshop.getId(), EnrollmentStatus.ACTIVE);

        if (activeEnrollments >= workshop.getMaxCapacity()) {
            throw new BusinessRuleException("El taller ya no tiene cupos disponibles");
        }
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public EnrollmentResponse enroll(@NotNull @Positive Long userId, @NotNull @Positive Long workshopId) {
        User user = getUser(userId);
        Workshop workshop = getWorkshop(workshopId);

        validateWorkshopForEnrollment(workshop);
        validateNoActiveEnrollment(userId, workshopId);
        validateAvailableCapacity(workshop);

        Enrollment enrollment = new Enrollment(user, workshop);
        Enrollment saved = enrollmentRepository.save(enrollment);

        return toResponse(saved);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void cancel(@NotNull @Positive Long userId, @NotNull @Positive Long workshopId) {
        getUser(userId);
        Workshop workshop = getWorkshop(workshopId);

        if (workshop.getStatus() != WorkshopStatus.SCHEDULED) {
            throw new BusinessRuleException("Solo puedes cancelar inscripciones en talleres programados");
        }

        Enrollment enrollment = enrollmentRepository.findByUserIdAndWorkshopIdAndStatus(
                userId, workshopId, EnrollmentStatus.ACTIVE
        ) . orElseThrow(() -> new ResourceNotFoundException("No tienes una inscripción activa en este taller"));

        enrollment.cancel();
        enrollmentRepository.save(enrollment);
    }

    @Transactional
    public attended(@NotNull @Positive Long userId, @NotNull @Positive Long workshopId, @NotNull @Valid AttendanceRequest request) {
        getUser(userId);
        Workshop workshop = getWorkshop(workshopId);

        if (workshop.getStatus() == WorkshopStatus.SCHEDULED || workshop.getStatus() != WorkshopStatus.CANCELLED) {
            throw new BusinessRuleException("Solo puedes registrar asistencia en talleres en progreso o finalizados");
        }

        Enrollment enrollment = enrollmentRepository.findByUserIdAndWorkshopIdAndStatus(
                userId, workshopId, EnrollmentStatus.ACTIVE
        ) . orElseThrow(() -> new ResourceNotFoundException("No tienes una inscripción activa en este taller"));

        Enrollment.attended(
                request.attended();

        return toResponse(Enrollment);
    }

    private EnrollmentResponse toResponse(Enrollment enrollment) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getUser().getId(),
                enrollment.getUser().getName(),
                enrollment.getWorkshop().getId(),
                enrollment.getWorkshop().getTitle(),
                enrollment.getEnrolledAt(),
                enrollment.getStatus()
        );
    }
}
