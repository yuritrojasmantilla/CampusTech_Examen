package cp.campus.campusTechHub.controller;


import cp.campus.campusTechHub.dto.WorkshopRequest;
import cp.campus.campusTechHub.dto.WorkshopResponse;
import cp.campus.campusTechHub.dto.WorkshopStatusRequest;
import cp.campus.campusTechHub.entity.WorkshopStatus;
import cp.campus.campusTechHub.service.WorkshopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;
import java.util.List;


@RestController
@RequestMapping("/api/workshops")
@Tag (name= "Workshops", description = "Creation, querying and management of workshops")
public class WorkshopController {


    private final WorkshopService workshopService;

    public WorkshopController(WorkshopService workshopService){
        this.workshopService = workshopService;
    }

    @PostMapping
    @Operation(summary = "Create a workshop", description = "Publishes a new workshop with initial status SCHEDULED")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Workshop created",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = WorkshopResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid data"
            )
    })
    public ResponseEntity<WorkshopResponse> create(@Valid @RequestBody WorkshopRequest request){
        WorkshopResponse result = workshopService.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(result.id())
                .toUri();
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping
    @Operation(summary = "List workshops", description = "Returns all workshops with their total and available seats")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "List of workshops"
            )
    })
    public ResponseEntity<List<WorkshopResponse>> findAll(@RequestParam(required = false) WorkshopStatus status,
                                                          @RequestParam(required = false) String category){
        return ResponseEntity.ok(workshopService.findAll(status,category));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a workshop by id", description = "Returns a workshop with its total and available seats")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Workshop found"),
            @ApiResponse(responseCode = "400", description = "Invalid data"),
            @ApiResponse(responseCode = "404", description = "Workshop not found")
    })
    public ResponseEntity<WorkshopResponse> findById(@PathVariable Long id){
        return ResponseEntity.ok(workshopService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a workshop", description = "Replaces the information of an existing workshop. The status is not modified")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Workshop updated"),
            @ApiResponse(responseCode = "400", description = "Invalid data"),
            @ApiResponse(responseCode = "404", description = "Workshop not found"),
            @ApiResponse(responseCode = "409", description = "Max capacity is lower than the active enrollments")
    })
    public ResponseEntity<WorkshopResponse> update(@PathVariable Long id, @Valid @RequestBody WorkshopRequest request){
        return ResponseEntity.ok(workshopService.update(id,request));
    }


    @PatchMapping("/{id}/status")
    @Operation(summary = "Change workshop status", description = "Updates only the operational status of a workshop")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status updated"),
            @ApiResponse(responseCode = "400", description = "Invalid status"),
            @ApiResponse(responseCode = "404", description = "Workshop not found"),
            @ApiResponse(responseCode = "409", description = "Workshop is already cancelled or completed")
    })
    public ResponseEntity<WorkshopResponse> changeStatus(@PathVariable Long id,
                                                         @Valid @RequestBody WorkshopStatusRequest request){
        return ResponseEntity.ok(workshopService.changeStatus(id,request));
    }


}
