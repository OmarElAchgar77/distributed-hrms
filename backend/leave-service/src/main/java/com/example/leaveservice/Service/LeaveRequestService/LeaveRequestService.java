package com.example.leaveservice.Service.LeaveRequestService;

import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface LeaveRequestService {

    // Submit a leave request
    LeaveResponseDto createRequest(LeaveRequestDto request);

    // List requests according to the user's role
     Page<LeaveResponseDto> getAllRequests(Pageable pageable) ;

    // Get a request by id
    LeaveResponseDto getRequestById(Long id);

    // Get my own requests
    Page<LeaveResponseDto> getMyRequests(Pageable pageable);

    // Approve a request
    LeaveResponseDto approveRequest(Long id);

    // Reject a request
    LeaveResponseDto rejectRequest(Long id, String reason);

    // Cancel a request
    LeaveResponseDto cancelRequest(Long id);
}