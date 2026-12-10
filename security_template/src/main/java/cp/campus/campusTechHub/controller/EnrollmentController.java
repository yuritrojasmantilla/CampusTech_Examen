package cp.campus.campusTechHub.controller;

import cp.campus.campusTechHub.dto.AttendanceRequest;
import cp.campus.campusTechHub.dto.EnrollmentResponse;
import cp.campus.campusTechHub.dto.WorkshopResponse;
import cp.campus.campusTechHub.dto.WorkshopStatusRequest;
import cp.campus.campusTechHub.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Enrollments",
        description = "Registration, cancellation, and history of workshop enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/workshops/{workshopId}/enrollments")
    @Operation(summary = "List active workshop enrollments",
            description = "Returns active enrollments for the specified workshop")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrollments returned"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Workshop not found")
    })
    public ResponseEntity<List<EnrollmentResponse>> listActiveByWorkshop(@PathVariable("workshopId") Long workshopId) {
        return ResponseEntity.ok(enrollmentService.listActiveByWorkshop(workshopId));
    }

    @GetMapping("/enrollments/my")
    @Operation(summary = "List my enrollments",
            description = "Returns the authenticated user's enrollment history")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrollments returned"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public ResponseEntity<List<EnrollmentResponse>> listMyEnrollments(Authentication authentication) {
        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(enrollmentService.listByUser(userId));
    }

    @PostMapping("/workshops/{workshopId}/enroll")
    @Operation(summary = "Enroll in a workshop",
            description = "Registers the authenticated user in a workshop")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Enrollment created"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "User or workshop not found"),
            @ApiResponse(responseCode = "409", description = "Enrollment rule violated")
    })
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable("workshopId") Long workshopId, Authentication authentication) {
        Long userId = getAuthenticatedUserId(authentication);

        EnrollmentResponse enrollment = enrollmentService.enroll(userId, workshopId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(enrollment);
    }

    @DeleteMapping("/workshops/{workshopId}/enroll")
    @Operation(summary = "Cancel an enrollment",
            description = "Cancels the authenticated user's workshop enrollment")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Enrollment cancelled"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Active enrollment not found"),
            @ApiResponse(responseCode = "409", description = "Cancellation rule violated")
    })
    public ResponseEntity<Void> cancel(@PathVariable("workshopId") Long workshopId, Authentication authentication) {
        Long userId = getAuthenticatedUserId(authentication);

        enrollmentService.cancel(userId, workshopId);

        return ResponseEntity.noContent().build();
    }

    private Long getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new BadCredentialsException("Autenticación requerida");
        }

        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException exception) {
            throw new BadCredentialsException("Identidad inválida");
        }
    }

    @PatchMapping("/workshops/{workshopId}/enrollments/{userId}/attendance")
    @Operation(summary = "Registrar Asistencia",
            description = "Registrar asistencia del usuario en un curso inscrito por este")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Attendance updated"),
            @ApiResponse(responseCode = "404", description = "Workshop not found"),
            @ApiResponse(responseCode = "409", description = "Workshop is already cancelled or completed")
    public ResponseEntity<EnrollmentResponse> changeAttendance(@PathVariable Long id, @Valid @RequestBody AttendanceRequest request) {
            return ResponseEntity.ok(enrollmentService.attended(id, request));
            }
}

