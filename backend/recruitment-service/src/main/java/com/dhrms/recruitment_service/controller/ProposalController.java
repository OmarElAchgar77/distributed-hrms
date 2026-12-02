package com.dhrms.recruitment_service.controller;

import com.dhrms.recruitment_service.dto.ProposalDto;
import com.dhrms.recruitment_service.dto.ProposalRequest;
import com.dhrms.recruitment_service.dto.ProposalRespondRequest;
import com.dhrms.recruitment_service.security.CurrentUser;
import com.dhrms.recruitment_service.service.ProposalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProposalController {

    private final ProposalService proposalService;

    @PostMapping("/applications/{applicationId}/proposals")
    public ResponseEntity<ProposalDto> send(@PathVariable Long applicationId, CurrentUser user,
                                            @Valid @RequestBody ProposalRequest request) {
        ProposalDto created = proposalService.send(applicationId, user, request);
        return ResponseEntity.created(URI.create("/api/proposals/" + created.id())).body(created);
    }

    // Hors contrat : le candidat retrouve l'id de sa proposition
    @GetMapping("/applications/{applicationId}/proposal")
    public ProposalDto byApplication(@PathVariable Long applicationId, CurrentUser user) {
        return proposalService.findByApplication(applicationId, user);
    }

    @GetMapping("/proposals/{id}")
    public ProposalDto getById(@PathVariable Long id, CurrentUser user) {
        return proposalService.findById(id, user);
    }

    @PatchMapping("/proposals/{id}/respond")
    public ProposalDto respond(@PathVariable Long id, CurrentUser user,
                               @Valid @RequestBody ProposalRespondRequest request) {
        return proposalService.respond(id, user, request);
    }
}