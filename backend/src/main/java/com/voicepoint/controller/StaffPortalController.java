package com.voicepoint.controller;

import com.voicepoint.dto.CatalogDtos.UserStatusUpdateRequest;
import com.voicepoint.dto.PortalDtos.*;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.PortalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasAnyRole('STAFF','ADMIN')")
public class StaffPortalController {
    private final PortalService portalService;

    public StaffPortalController(PortalService portalService) {
        this.portalService = portalService;
    }

    @GetMapping("/students")
    public List<StudentResponse> listStudents(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return portalService.listStudents(principal.getId(), principal.getRole());
    }

    @PostMapping("/students")
    public ResponseEntity<StudentResponse> createStudent(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody StudentCreateRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(portalService.createStudent(principal.getId(), principal.getRole(), req));
    }

    @PutMapping("/students/{id}/status")
    public StudentResponse updateStudentStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UserStatusUpdateRequest req
    ) {
        return portalService.updateStudentStatus(principal.getId(), principal.getRole(), id, req);
    }

    @GetMapping("/campaigns")
    public List<CampaignResponse> listCampaigns(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return portalService.listCampaignsForStaff(principal.getId(), principal.getRole());
    }

    @PostMapping("/campaigns")
    public ResponseEntity<CampaignResponse> createCampaign(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody CampaignCreateRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(portalService.createCampaign(principal.getId(), principal.getRole(), req));
    }

    @PutMapping("/campaigns/{id}/due-date")
    public CampaignResponse updateDueDate(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CampaignDueDateRequest req
    ) {
        return portalService.updateCampaignDueDate(principal.getId(), principal.getRole(), id, req);
    }

    @GetMapping("/campaigns/{id}/report")
    public CampaignReportResponse campaignReport(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id
    ) {
        return portalService.getCampaignReport(principal.getId(), principal.getRole(), id);
    }

    @PostMapping("/campaigns/{id}/notify-pending")
    public NotifyResultResponse notifyPending(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(required = false) Long studentId
    ) {
        return portalService.notifyPendingForCampaign(principal.getId(), principal.getRole(), id, studentId);
    }
}
