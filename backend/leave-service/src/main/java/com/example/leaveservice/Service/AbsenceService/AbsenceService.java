package com.example.leaveservice.Service.AbsenceService;

import com.example.leaveservice.dto.request.AbsenceJustificationRequest;
import com.example.leaveservice.dto.response.AbsenceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceService {

    // Get all absences
    Page<AbsenceResponse> getAllAbsences(Pageable pageable);

    // Get the details of an absence
    AbsenceResponse getAbsenceById(Long id);

    // Add or update a justification
    AbsenceResponse justifyAbsence(Long id, AbsenceJustificationRequest request);

    Page<AbsenceResponse> getMyAbsences(Pageable pageable);

    void detectAbsences(LocalDate date) ;
}