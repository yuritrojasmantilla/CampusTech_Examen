package cp.campus.campusTechHub.config;

import cp.campus.campusTechHub.entity.Role;
import cp.campus.campusTechHub.entity.User;
import cp.campus.campusTechHub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
    @Bean
    public CommandLineRunner commandLineRunner (
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email}") String email,
            @Value("${app.admin.password}") String password){
        return args -> {
            if (userRepository.existsByRole(Role.ADMIN)){
                return;
            }
            User user = new User(
                    "Administrador",
                    email.strip().toLowerCase(),
                    passwordEncoder.encode(password),
                    Role.ADMIN
            );
            userRepository.save(user);

        };
    }
}
