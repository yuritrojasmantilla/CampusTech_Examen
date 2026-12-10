package cp.campus.campusTechHub.entity;

import cp.campus.campusTechHub.exceptions.BusinessRuleException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "enrollments")
@NoArgsConstructor
@Getter
public class Enrollment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime enrolledAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    @Column(nullable = false)
    private Boolean attended = false;

    @ManyToOne(optional = false) // A user can have many enrollments.
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false) // A workshop can have many enrollments.
    @JoinColumn(name = "workshop_id", nullable = false)
    private Workshop workshop;

    public Enrollment(User user, Workshop workshop) {
        this.user = user;
        this.workshop = workshop;
    }

    public void cancel() {
        if (status != EnrollmentStatus.ACTIVE) {
            throw new BusinessRuleException("Solo se pueden cancelar inscripciones activas");
        }

        this.status = EnrollmentStatus.CANCELLED;
    }
}
