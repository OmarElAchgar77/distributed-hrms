package com.example.leaveservice.Web.LeaveBalanceController;

import com.example.leaveservice.dto.request.BalanceAdjustmentRequest;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;
import org.springframework.http.ResponseEntity;

public interface LeaveBalanceController {

    //GET /api/leave-balances/me
   ResponseEntity<LeaveBalanceResponse> getMyBalance();

    //GET /api/leave-balances/{employeeId}
    ResponseEntity<LeaveBalanceResponse> getBalanceByEmployeeId(Long employeeId);

   //POST /api/leave-balances/{employeeId}/adjustments
    ResponseEntity<LeaveBalanceResponse> adjustBalance(Long employeeId, BalanceAdjustmentRequest request
    );
}
