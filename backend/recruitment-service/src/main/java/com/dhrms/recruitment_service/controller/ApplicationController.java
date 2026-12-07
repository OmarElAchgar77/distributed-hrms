package com.dhrms.recruitment_service.controller;

import com.dhrms.recruitment_service.domain.ApplicationStatus;
import com.dhrms.recruitment_service.dto.ApplicationRequest;
import com.dhrms.recruitment_service.dto.ApplicationResponse;
import com.dhrms.recruitment_service.dto.ApplicationStatusRequest;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.security.CurrentUser;
import com.dhrms.recruitment_service.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationResponse> submit(CurrentUser user,
                                                      @Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse created = applicationService.submit(user, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/me")
    public List<ApplicationResponse> mine(CurrentUser user) {
        return applicationService.findMine(user);
    }

    @GetMapping
    public PageResponse<ApplicationResponse> list(
            CurrentUser user,
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 20, sort = "submittedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return applicationService.findAll(user, status, pageable);
    }

    @GetMapping("/{id}")
    public ApplicationResponse getById(@PathVariable Long id, CurrentUser user) {
        return applicationService.findById(id, user);
    }

    @PatchMapping("/{id}/status")
    public ApplicationResponse changeStatus(@PathVariable Long id, CurrentUser user,
                                            @Valid @RequestBody ApplicationStatusRequest request) {
        return applicationService.changeStatus(id, user, request.status());
    }

    @PostMapping("/{id}/withdraw")
    public ApplicationResponse withdraw(@PathVariable Long id, CurrentUser user) {
        return applicationService.withdraw(id, user);
    }

    @PostMapping("/{id}/accept")
    public ApplicationResponse accept(@PathVariable Long id, CurrentUser user) {
        return applicationService.accept(id, user);
    }
}