package com.dhrms.recruitment_service.controller;

import com.dhrms.recruitment_service.dto.InterviewRequest;
import com.dhrms.recruitment_service.dto.InterviewResponse;
import com.dhrms.recruitment_service.dto.InterviewResultRequest;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.security.CurrentUser;
import com.dhrms.recruitment_service.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/applications/{applicationId}/interviews")
    public ResponseEntity<InterviewResponse> schedule(@PathVariable Long applicationId, CurrentUser user,
                                                      @Valid @RequestBody InterviewRequest request) {
        InterviewResponse created = interviewService.schedule(applicationId, user, request);
        return ResponseEntity.created(URI.create("/api/interviews/" + created.id())).body(created);
    }

    // Hors contrat : permet au candidat de voir ses convocations
    @GetMapping("/applications/{applicationId}/interviews")
    public List<InterviewResponse> byApplication(@PathVariable Long applicationId, CurrentUser user) {
        return interviewService.findByApplication(applicationId, user);
    }

    @GetMapping("/interviews")
    public PageResponse<InterviewResponse> list(
            CurrentUser user,
            @PageableDefault(size = 20, sort = "interviewDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return interviewService.findAll(user, pageable);
    }

    @GetMapping("/interviews/{id}")
    public InterviewResponse getById(@PathVariable Long id, CurrentUser user) {
        return interviewService.findById(id, user);
    }

    @PutMapping("/interviews/{id}")
    public InterviewResponse update(@PathVariable Long id, CurrentUser user,
                                    @Valid @RequestBody InterviewRequest request) {
        return interviewService.update(id, user, request);
    }

    @PatchMapping("/interviews/{id}/result")
    public InterviewResponse recordResult(@PathVariable Long id, CurrentUser user,
                                          @Valid @RequestBody InterviewResultRequest request) {
        return interviewService.recordResult(id, user, request);
    }
}