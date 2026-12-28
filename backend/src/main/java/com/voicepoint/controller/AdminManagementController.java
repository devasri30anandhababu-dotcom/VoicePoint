package com.voicepoint.controller;

import com.voicepoint.dto.AuthDtos.UserResponse;
import com.voicepoint.dto.CatalogDtos.*;
import com.voicepoint.security.CustomUserPrincipal;
import com.voicepoint.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminManagementController {
    private final CatalogService catalogService;

    public AdminManagementController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    // Staff
    @GetMapping("/staff")
    public List<StaffResponse> listStaff() { return catalogService.listAllStaff(); }

    @PostMapping("/staff")
    public ResponseEntity<StaffResponse> createStaff(@Valid @RequestBody StaffCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createStaff(req));
    }

    @PutMapping("/staff/{id}")
    public StaffResponse updateStaff(@PathVariable Long id, @Valid @RequestBody StaffUpdateRequest req) {
        return catalogService.updateStaff(id, req);
    }

    @DeleteMapping("/staff/{id}")
    public ResponseEntity<Void> deleteStaff(@PathVariable Long id) {
        catalogService.deactivateStaff(id);
        return ResponseEntity.noContent().build();
    }

    // Departments
    @GetMapping("/departments")
    public List<DepartmentResponse> listDepartments() { return catalogService.listAllDepartments(); }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createDepartment(req));
    }

    @PutMapping("/departments/{id}")
    public DepartmentResponse updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest req) {
        return catalogService.updateDepartment(id, req);
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        catalogService.deactivateDepartment(id);
        return ResponseEntity.noContent().build();
    }

    // Categories
    @GetMapping("/categories")
    public List<CategoryResponse> listCategories() { return catalogService.listAllCategories(); }

    @PostMapping("/categories")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createCategory(req));
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return catalogService.updateCategory(id, req);
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        catalogService.deactivateCategory(id);
        return ResponseEntity.noContent().build();
    }

    // Feedback Types
    @GetMapping("/feedback-types")
    public List<FeedbackTypeResponse> listTypes() { return catalogService.listAllTypes(); }

    @PostMapping("/feedback-types")
    public ResponseEntity<FeedbackTypeResponse> createType(@Valid @RequestBody FeedbackTypeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createType(req));
    }

    @PutMapping("/feedback-types/{id}")
    public FeedbackTypeResponse updateType(@PathVariable Long id, @Valid @RequestBody FeedbackTypeRequest req) {
        return catalogService.updateType(id, req);
    }

    @DeleteMapping("/feedback-types/{id}")
    public ResponseEntity<Void> deleteType(@PathVariable Long id) {
        catalogService.deactivateType(id);
        return ResponseEntity.noContent().build();
    }

    // Users
    @GetMapping("/users")
    public List<UserResponse> listUsers() { return catalogService.listAllUsers(); }

    @PutMapping("/users/{id}/status")
    public UserResponse updateUserStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UserStatusUpdateRequest req
    ) {
        return catalogService.updateUserStatus(id, principal.getId(), req.active());
    }
}
