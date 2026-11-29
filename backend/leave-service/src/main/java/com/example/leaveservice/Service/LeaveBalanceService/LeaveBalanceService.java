package com.example.leaveservice.Service.LeaveBalanceService;

import com.example.leaveservice.Entity.LeaveRequest;
import com.example.leaveservice.dto.request.BalanceAdjustmentRequest;
import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveBalanceResponse;

public interface LeaveBalanceService {

    // Get my own balance
    LeaveBalanceResponse getMyBalance();

    // Get an employee's balance
    LeaveBalanceResponse getBalanceByEmployeeId(Long employeeId);

    // Adjust an employee's balance (HR)
    LeaveBalanceResponse adjustBalance(Long employeeId, BalanceAdjustmentRequest request);

     void initializeBalance(Long employeeId) ;

     void deductLeaveBalance(LeaveRequest request) ;

    }