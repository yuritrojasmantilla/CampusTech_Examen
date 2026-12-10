package cp.campus.campusTechHub.entity;

import cp.campus.campusTechHub.exceptions.BusinessRuleException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "workshops")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class  Workshop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 150)
    private String mentor;

    @Column(nullable = false, length = 150)
    private String category;

    @Column(nullable = false)
    private LocalDateTime dateTime;

    @Column(nullable = false)
    private Integer maxCapacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 50)
    private WorkshopStatus status;

    public Workshop(String title, String description, String mentor, String category, LocalDateTime dateTime, Integer maxCapacity){
        this.title = title;
        this.description = description;
        this.mentor = mentor;
        this.category = category;
        this.dateTime = dateTime;
        this.maxCapacity = maxCapacity;
        this.status = WorkshopStatus.SCHEDULED;
    }

    public void update(
        String title,
        String description,
        String mentor,
        String category,
        LocalDateTime dateTime,
        Integer maxCapacity
    ){
      this.title=title;
      this.description=description;
      this.mentor = mentor;
      this.category = category;
      this.dateTime = dateTime;
      this.maxCapacity = maxCapacity;

    }

    public void changeStatus(WorkshopStatus newStatus){
        if (this.status == WorkshopStatus.CANCELLED || this.status == WorkshopStatus.COMPLETED){
            throw new BusinessRuleException("Workshop is already " + this.status + " and its status can no longer be changed");
        }
        this.status = newStatus;
    }




}
