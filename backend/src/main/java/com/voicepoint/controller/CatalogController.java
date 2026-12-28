package com.voicepoint.controller;

import com.voicepoint.dto.CatalogDtos.*;
import com.voicepoint.service.CatalogService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/departments")
    public List<DepartmentResponse> departments() {
        return catalogService.listActiveDepartments();
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return catalogService.listActiveCategories();
    }

    @GetMapping("/feedback-types")
    public List<FeedbackTypeResponse> feedbackTypes() {
        return catalogService.listActiveTypes();
    }

    @GetMapping("/staff")
    public List<PublicStaffOption> staffOptions() {
        return catalogService.listPublicStaffOptions();
    }
}
