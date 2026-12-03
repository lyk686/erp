package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.*;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SystemController {
    private final UserService userService;
    private final QueryService queryService;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResult<UserVO> listUsers(@Valid @ModelAttribute PageQuery query) {
        return queryService.users(query);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResult<AuditLog> listAudit(@Valid @ModelAttribute PageQuery query) {
        return queryService.audit(query);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public List<String> roles() {
        return UserService.ROLES;
    }

    @PostMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ActionResult create(
            @Valid @RequestBody UserCreateRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return userService.create(request, key);
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ActionResult update(
            @PathVariable long id,
            @Valid @RequestBody UserUpdateRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return userService.update(id, request, key);
    }
}
