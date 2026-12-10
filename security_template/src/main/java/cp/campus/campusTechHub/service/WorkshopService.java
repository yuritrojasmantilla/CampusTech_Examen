package cp.campus.campusTechHub.service;

import cp.campus.campusTechHub.dto.WorkshopRequest;
import cp.campus.campusTechHub.dto.WorkshopResponse;
import cp.campus.campusTechHub.dto.WorkshopStatusRequest;
import cp.campus.campusTechHub.entity.EnrollmentStatus;
import cp.campus.campusTechHub.entity.Workshop;
import cp.campus.campusTechHub.entity.WorkshopStatus;
import cp.campus.campusTechHub.exceptions.BusinessRuleException;
import cp.campus.campusTechHub.exceptions.ResourceNotFoundException;
import cp.campus.campusTechHub.repository.EnrollmentRepository;
import cp.campus.campusTechHub.repository.WorkshopRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@Transactional(readOnly = true)
public class WorkshopService {

    private final WorkshopRepository workshopRepository;
    private final EnrollmentRepository enrollmentRepository;

    public WorkshopService(WorkshopRepository workshopRepository,EnrollmentRepository enrollmentRepository) {
        this.workshopRepository = workshopRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional
    public WorkshopResponse create(@NotNull @Valid WorkshopRequest request) {
        Workshop workshop = new Workshop(
                request.title().strip(),
                request.description().strip(),
                request.mentor().strip(),
                request.category().strip(),
                request.dateTime(),
                request.maxCapacity());

        Workshop saved = workshopRepository.save(workshop);

        return toResponse(saved);

    }

    public List<WorkshopResponse> findAll(WorkshopStatus status, String category) {
        boolean hasStatus = status != null;
        boolean hasCategory = category != null && !category.isBlank();
        List<Workshop> workshops;

        if (hasStatus && hasCategory) {
            workshops = workshopRepository.findByStatusAndCategoryIgnoreCase(status, category.strip());
        } else if (hasStatus) {
            workshops = workshopRepository.findByStatus(status);
        } else if (hasCategory) {
            workshops = workshopRepository.findByCategoryIgnoreCase(category.strip());
        } else {
            workshops = workshopRepository.findAll();
        }


        return workshops
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public WorkshopResponse findById(@NotNull @Positive Long id){
        return toResponse(findWorkshop(id));
    }


    private Workshop findWorkshop(Long id) {
        return workshopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el taller con id " + id));
    }

    @Transactional
    public WorkshopResponse update (@NotNull @Positive Long id,@NotNull @Valid WorkshopRequest request){
        Workshop workshop = findWorkshop(id);

        int occupiedSeats = countActiveEnrollments(workshop.getId());

        if (occupiedSeats > request.maxCapacity()){
            throw new BusinessRuleException("No se puede reducir la capacidad máxima a " + request.maxCapacity() + ": el taller ya tiene " + occupiedSeats + " inscripciones activas");
        }


        workshop.update(
                request.title().strip(),
                request.description().strip(),
                request.mentor().strip(),
                request.category().strip(),
                request.dateTime(),
                request.maxCapacity());

        return toResponse(workshop);
    }

    @Transactional
    public WorkshopResponse changeStatus (@NotNull @Positive Long id,@NotNull @Valid WorkshopStatusRequest request){
        Workshop workshop = findWorkshop(id);
        workshop.changeStatus(
                request.status()
        );

        return toResponse(workshop);
    }

    private WorkshopResponse toResponse(Workshop workshop){

        int occupiedSeats = countActiveEnrollments(workshop.getId());
        int availableSeats = workshop.getMaxCapacity() - occupiedSeats;

        return new WorkshopResponse(
                workshop.getId(),
                workshop.getTitle(),
                workshop.getDescription(),
                workshop.getMentor(),
                workshop.getCategory(),
                workshop.getDateTime(),
                workshop.getMaxCapacity(),
                workshop.getStatus(),
                occupiedSeats,
                availableSeats
        );
    }

    private int countActiveEnrollments(Long workshopId){
        Long occupiedSeats = enrollmentRepository.countByWorkshopIdAndStatus(workshopId, EnrollmentStatus.ACTIVE);
        return occupiedSeats.intValue();
    }


}
