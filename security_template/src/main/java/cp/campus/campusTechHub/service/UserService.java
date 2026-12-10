package cp.campus.campusTechHub.service;

import cp.campus.campusTechHub.dto.UserRequest;
import cp.campus.campusTechHub.dto.UserResponse;
import cp.campus.campusTechHub.entity.User;
import cp.campus.campusTechHub.exceptions.BusinessRuleException;
import cp.campus.campusTechHub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;



@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService( UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(UserRequest request){
        String email = request.email().strip().toLowerCase();
        if (userRepository.existsByEmail(email)){
            throw new BusinessRuleException("A user with --" + email + "-- already exists");
        }
        User user = new User(
                request.name().strip(),
                email,
                passwordEncoder.encode(request.password()),
                request.role()
        );

        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(){
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    private UserResponse toResponse(User user){
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
