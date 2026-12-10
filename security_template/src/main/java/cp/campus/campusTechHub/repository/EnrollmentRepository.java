package cp.campus.campusTechHub.repository;

import cp.campus.campusTechHub.entity.Enrollment;
import cp.campus.campusTechHub.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    //save()
    //findById()
    //findAll()

    boolean existsByUserIdAndWorkshopIdAndStatus(Long userId, Long workshopId, EnrollmentStatus status);

    Long countByWorkshopIdAndStatus(Long workshopId, EnrollmentStatus status);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.user
            JOIN FETCH e.workshop
            WHERE e.user.id = :userId
            ORDER BY e.enrolledAt DESC
            """)
    List<Enrollment> findByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.user
            JOIN FETCH e.workshop
            WHERE e.workshop.id = :workshopId AND e.status = :status
            ORDER BY e.enrolledAt ASC
            """)
    List<Enrollment> findByWorkshopIdAndStatus(@Param("workshopId") Long workshopId,
                                               @Param("status") EnrollmentStatus status);

    Optional<Enrollment> findByUserIdAndWorkshopIdAndStatus(Long userId, Long workshopId, EnrollmentStatus status);
}
