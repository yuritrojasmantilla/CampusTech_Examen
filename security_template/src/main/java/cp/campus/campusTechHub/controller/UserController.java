package cp.campus.campusTechHub.controller;


import cp.campus.campusTechHub.dto.UserRequest;
import cp.campus.campusTechHub.dto.UserResponse;
import cp.campus.campusTechHub.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User management for the platform. Only administrators can create users.")
public class UserController {
    private final UserService userService;


    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @Operation(summary = "Create user",description = "Registers a new USER or ADMIN. The email must be unique and the password is stored encrypted.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created"),
            @ApiResponse(responseCode = "400", description = "Invalid data (malformed email, short password, missing fields)"),
            @ApiResponse(responseCode = "409", description = "A user with that email already exists")
    })
    public ResponseEntity<UserResponse> create (
            @Valid
            @RequestBody
            UserRequest request
            ){
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @GetMapping
    @Operation(summary = "List users" , description = "Returns all registered users. Passwords are never included")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of users returned"),
    })
    public ResponseEntity<List<UserResponse>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }



}
