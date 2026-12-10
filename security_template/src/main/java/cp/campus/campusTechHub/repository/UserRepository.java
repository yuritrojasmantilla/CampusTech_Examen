package cp.campus.campusTechHub.repository;

import cp.campus.campusTechHub.entity.Role;
import cp.campus.campusTechHub.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User,Long> {
    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    Optional<User> findByEmail(String email);

}
