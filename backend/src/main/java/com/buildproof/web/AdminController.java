package com.buildproof.web;

import com.buildproof.config.CurrentUser;
import com.buildproof.dto.ProgressDtos.StatsResponse;
import com.buildproof.dto.UserDtos.RoleRequest;
import com.buildproof.dto.UserDtos.UserDto;
import com.buildproof.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('AUTHOR','ADMIN')")
    public StatsResponse stats() {
        return admin.stats();
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserDto> users() {
        return admin.listUsers();
    }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto setRole(@PathVariable UUID id, @Valid @RequestBody RoleRequest req, Authentication auth) {
        return admin.setRole(CurrentUser.id(auth), id, req.role());
    }
}
