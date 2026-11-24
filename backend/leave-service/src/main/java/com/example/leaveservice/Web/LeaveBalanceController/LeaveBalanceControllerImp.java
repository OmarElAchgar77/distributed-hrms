package com.example.leaveservice.Web.LeaveBalanceController;

import com.example.leaveservice.Service.LeaveBalanceService.LeaveBalanceService;
import com.example.leaveservice.dto.request.BalanceAdjustmentRequest;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leave-balances")
@RequiredArgsConstructor
public class LeaveBalanceControllerImp implements LeaveBalanceController {

    private final LeaveBalanceService leaveBalanceService;

    // GET - Current employee balance (Tous les utilisateurs connectés peuvent voir leur propre solde)
    @PreAuthorize("hasAnyAuthority('EMPLOYEE', 'MANAGER', 'HR_ADMIN')")
    @GetMapping("/me")
    public ResponseEntity<LeaveBalanceResponse> getMyBalance() {
        return ResponseEntity.ok(
                leaveBalanceService.getMyBalance()
        );
    }

    // GET - Employee balance (HR_ADMIN et MANAGER — si le manager peut consulter le solde de son équipe)
    @PreAuthorize("hasAnyAuthority('MANAGER', 'HR_ADMIN')")
    @GetMapping("/{employeeId}")
    public ResponseEntity<LeaveBalanceResponse> getBalanceByEmployeeId(
            @PathVariable Long employeeId) {

        return ResponseEntity.ok(
                leaveBalanceService.getBalanceByEmployeeId(employeeId)
        );
    }

    // POST - Adjust employee balance (Strictement réservé à HR_ADMIN)
    @PreAuthorize("hasAuthority('HR_ADMIN')")
    @PostMapping("/{employeeId}/adjustments")
    public ResponseEntity<LeaveBalanceResponse> adjustBalance(
            @PathVariable Long employeeId,
            @Valid @RequestBody BalanceAdjustmentRequest request) {

        return ResponseEntity.ok(
                leaveBalanceService.adjustBalance(employeeId, request)
        );
    }
}