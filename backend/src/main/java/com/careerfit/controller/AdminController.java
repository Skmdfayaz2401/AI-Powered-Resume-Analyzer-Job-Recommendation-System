package com.careerfit.controller;

import com.careerfit.dto.admin.AdminOverviewResponse;
import com.careerfit.dto.admin.AdminUserUpdateRequest;
import com.careerfit.dto.user.UserProfileResponse;
import com.careerfit.security.UserPrincipal;
import com.careerfit.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewResponse> getOverview() {
        return ResponseEntity.ok(adminService.getOverview());
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<UserProfileResponse> updateUser(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id,
        @Valid @RequestBody AdminUserUpdateRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUser(principal.getId(), id, request));
    }
}
