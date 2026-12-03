package com.example.leaveservice.Web.AbsenceController;


import com.example.leaveservice.Service.AbsenceService.AbsenceService;
import com.example.leaveservice.dto.request.AbsenceJustificationRequest;
import com.example.leaveservice.dto.response.AbsenceResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/absences")
@RequiredArgsConstructor
public class AbsenceControllerImp implements AbsenceController {

    private final AbsenceService absenceService;

    // GET ALL ABSENCES : RH uniquement
    @GetMapping
    @PreAuthorize("hasAuthority('HR_ADMIN')")
    public ResponseEntity<Page<AbsenceResponse>> getAllAbsences(
            Pageable pageable) {

        return ResponseEntity.ok(
                absenceService.getAllAbsences(pageable)
        );
    }

    // GET ABSENCE BY ID
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    @GetMapping("/{id}")
    public ResponseEntity<AbsenceResponse> getAbsenceById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                absenceService.getAbsenceById(id)
        );
    }

    // JUSTIFY ABSENCE
    @PatchMapping("/{id}/justification")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<AbsenceResponse> justifyAbsence(
            @PathVariable Long id,
            @Valid @RequestBody AbsenceJustificationRequest request) {

        return ResponseEntity.ok(
                absenceService.justifyAbsence(id, request)
        );
    }

    @GetMapping("/my-absences")
    @PreAuthorize("hasAnyAuthority('HR_ADMIN', 'MANAGER', 'EMPLOYEE')")
    @Override
    public ResponseEntity<Page<AbsenceResponse>> getMyAbsences(Pageable pageable) {
        return ResponseEntity.ok(absenceService.getMyAbsences(pageable));
    }
}
