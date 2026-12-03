package com.example.leaveservice.Web.LeaveRequestController;


import com.example.leaveservice.Service.LeaveRequestService.LeaveRequestService;
import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveResponseDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveRequestControllerImp implements LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    // Submit leave request
    @PostMapping
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<LeaveResponseDto> createRequest(
            @Valid @RequestBody LeaveRequestDto request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveRequestService.createRequest(request));
    }

    // List requests according to user's role
    @GetMapping
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER')")
    public ResponseEntity<Page<LeaveResponseDto>> getAllRequests(Pageable pageable) {

        return ResponseEntity.ok(
                leaveRequestService.getAllRequests(pageable)
        );
    }

    // Get leave details
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<LeaveResponseDto> getRequestById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                leaveRequestService.getRequestById(id)
        );
    }

    // Get own requests
    @GetMapping("/me")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<Page<LeaveResponseDto>> getMyRequests(Pageable pageable) {

        return ResponseEntity.ok(
                leaveRequestService.getMyRequests(pageable)
        );
    }

    // Approve request
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER')")
    public ResponseEntity<LeaveResponseDto> approveRequest(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                leaveRequestService.approveRequest(id)
        );
    }

    // Reject request
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER')")
    public ResponseEntity<LeaveResponseDto> rejectRequest(
            @PathVariable Long id,
            @Valid @RequestBody String reason) {

        return ResponseEntity.ok(
                leaveRequestService.rejectRequest(
                        id,
                        reason
                )
        );
    }

    // Cancel request
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<LeaveResponseDto> cancelRequest(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                leaveRequestService.cancelRequest(id)
        );
    }}
