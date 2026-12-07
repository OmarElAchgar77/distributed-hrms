package com.dhrms.recruitment_service.controller;

import com.dhrms.recruitment_service.dto.OnboardingDto;
import com.dhrms.recruitment_service.dto.OnboardingRequest;
import com.dhrms.recruitment_service.dto.OnboardingStatusRequest;
import com.dhrms.recruitment_service.dto.OnboardingStepsRequest;
import com.dhrms.recruitment_service.security.CurrentUser;
import com.dhrms.recruitment_service.service.OnboardingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/onboarding")
@RequiredArgsConstructor
public class OnboardingController {

    private final OnboardingService onboardingService;

    @PostMapping
    public ResponseEntity<OnboardingDto> create(CurrentUser user, @Valid @RequestBody OnboardingRequest request) {
        OnboardingDto created = onboardingService.create(user, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public OnboardingDto getById(@PathVariable Long id, CurrentUser user) {
        return onboardingService.findById(id, user);
    }

    @PatchMapping("/{id}/status")
    public OnboardingDto updateStatus(@PathVariable Long id, CurrentUser user,
                                      @Valid @RequestBody OnboardingStatusRequest request) {
        return onboardingService.updateStatus(id, user, request.status());
    }

    @PatchMapping("/{id}/steps")
    public OnboardingDto updateSteps(@PathVariable Long id, CurrentUser user,
                                     @Valid @RequestBody OnboardingStepsRequest request) {
        return onboardingService.updateSteps(id, user, request.steps());
    }
}