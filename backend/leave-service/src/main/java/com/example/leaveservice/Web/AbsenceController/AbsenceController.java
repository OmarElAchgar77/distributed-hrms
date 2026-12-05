package com.example.leaveservice.Web.AbsenceController;

import com.example.leaveservice.dto.request.AbsenceJustificationRequest;
import com.example.leaveservice.dto.response.AbsenceResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

public interface AbsenceController {

     ResponseEntity<Page<AbsenceResponse>> getAllAbsences(Pageable pageable) ;

     ResponseEntity<AbsenceResponse> getAbsenceById(Long id);

     ResponseEntity<AbsenceResponse> justifyAbsence( Long id, AbsenceJustificationRequest request) ;

     ResponseEntity<Page<AbsenceResponse>> getMyAbsences(Pageable pageable);

}
