package com.dhrms.recruitment_service.controller;

import com.dhrms.recruitment_service.domain.DocumentType;
import com.dhrms.recruitment_service.dto.CandidateRequest;
import com.dhrms.recruitment_service.dto.CandidateResponse;
import com.dhrms.recruitment_service.dto.PageResponse;
import com.dhrms.recruitment_service.security.CurrentUser;
import com.dhrms.recruitment_service.service.CandidateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
public class CandidateController {

    private final CandidateService candidateService;

    @PostMapping
    public ResponseEntity<CandidateResponse> create(CurrentUser user,
                                                    @Valid @RequestBody CandidateRequest request) {
        CandidateResponse created = candidateService.create(user, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/me")
    public CandidateResponse me(CurrentUser user) {
        return candidateService.getMe(user);
    }

    @GetMapping
    public PageResponse<CandidateResponse> list(
            CurrentUser user,
            @PageableDefault(size = 20, sort = "lastName", direction = Sort.Direction.ASC) Pageable pageable) {
        return candidateService.findAll(user, pageable);
    }

    @GetMapping("/{id}")
    public CandidateResponse getById(@PathVariable Long id, CurrentUser user) {
        return candidateService.findById(id, user);
    }

    @PutMapping("/{id}")
    public CandidateResponse update(@PathVariable Long id, CurrentUser user,
                                    @Valid @RequestBody CandidateRequest request) {
        return candidateService.update(id, user, request);
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CandidateResponse upload(@PathVariable Long id, CurrentUser user,
                                    @RequestParam("type") DocumentType type,
                                    @RequestParam("file") MultipartFile file) {
        return candidateService.uploadDocument(id, user, type, file);
    }

    @GetMapping("/{id}/documents/{type}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable DocumentType type,
                                             CurrentUser user) {
        CandidateService.DocumentDownload doc = candidateService.downloadDocument(id, user, type);
        return ResponseEntity.ok()
                .contentType(doc.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(doc.fileName()).build().toString())
                .body(doc.resource());
    }
}