package com.voicepoint.controller;

import com.voicepoint.dto.FeedbackDtos.FeedbackDetail;
import com.voicepoint.dto.PortalDtos.StudentCampaignStatusItem;
import com.voicepoint.dto.PortalDtos.StudentCampaignSubmitRequest;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.PortalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/campaigns")
public class StudentCampaignController {
    private final PortalService portalService;

    public StudentCampaignController(PortalService portalService) {
        this.portalService = portalService;
    }

    @GetMapping("/my")
    public List<StudentCampaignStatusItem> myCampaigns(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return portalService.listCampaignsForStudent(principal.getId());
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<FeedbackDetail> submit(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody StudentCampaignSubmitRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(portalService.submitCampaignFeedback(principal.getId(), id, req));
    }
}
