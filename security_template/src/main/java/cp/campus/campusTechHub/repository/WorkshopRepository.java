package cp.campus.campusTechHub.repository;

import cp.campus.campusTechHub.entity.Workshop;
import cp.campus.campusTechHub.entity.WorkshopStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkshopRepository extends JpaRepository<Workshop, Long> {

    List<Workshop> findByStatus(WorkshopStatus status);

    List<Workshop> findByCategoryIgnoreCase(String category);

    List<Workshop> findByStatusAndCategoryIgnoreCase(WorkshopStatus status, String category);

}
