package com.dhrms.recruitment_service.controller;

import com.dhrms.recruitment_service.domain.OfferStatus;
import com.dhrms.recruitment_service.dto.JobOfferRequest;
import com.dhrms.recruitment_service.dto.JobOfferResponse;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.dto.StatusUpdateRequest;
import com.dhrms.recruitment_service.service.JobOfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.dhrms.recruitment_service.security.SecurityUtils;

import java.net.URI;

@RestController
@RequestMapping("/api/job-offers")
@RequiredArgsConstructor
public class JobOfferController {

    private final JobOfferService jobOfferService;

    @PostMapping
    public ResponseEntity<JobOfferResponse> create(@Valid @RequestBody JobOfferRequest request) {
        JobOfferResponse created = jobOfferService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

      @GetMapping
    public PageResponse<JobOfferResponse> list(
            @RequestParam(required = false) OfferStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return jobOfferService.findAll(status, pageable, SecurityUtils.isStaffNow());
    }

    @GetMapping("/{id}")
    public JobOfferResponse getById(@PathVariable Long id) {
        return jobOfferService.findById(id, SecurityUtils.isStaffNow());
    }

    @PutMapping("/{id}")
    public JobOfferResponse update(@PathVariable Long id, @Valid @RequestBody JobOfferRequest request) {
        return jobOfferService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public JobOfferResponse changeStatus(@PathVariable Long id,
                                         @Valid @RequestBody StatusUpdateRequest request) {
        return jobOfferService.changeStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        jobOfferService.delete(id);
        return ResponseEntity.noContent().build();
    }
}