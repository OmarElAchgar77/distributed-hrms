package com.example.leaveservice.Web.LeaveRequestController;

import com.example.leaveservice.dto.request.LeaveRequestDto;
import com.example.leaveservice.dto.response.LeaveResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;



public interface LeaveRequestController {

    ResponseEntity<LeaveResponseDto> createRequest(LeaveRequestDto request);
    ResponseEntity<Page<LeaveResponseDto>> getAllRequests(Pageable pageable);
    ResponseEntity<LeaveResponseDto> getRequestById(Long id);
    ResponseEntity<Page<LeaveResponseDto>> getMyRequests(Pageable pageable);
    ResponseEntity<LeaveResponseDto> approveRequest(Long id);
    ResponseEntity<LeaveResponseDto> rejectRequest(Long id, String reason);
    ResponseEntity<LeaveResponseDto> cancelRequest(Long id);

}
