package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.PasswordChangeRequest;
import com.chengchuan.erp.security.ErpUser;
import com.chengchuan.erp.service.UserService;
import com.chengchuan.erp.vo.*;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {
    private final UserService userService;
    private final com.chengchuan.erp.security.AccessPolicy accessPolicy;

    @GetMapping("/health")
    public HealthVO health() {
        return new HealthVO("UP", "澄川ERP", System.getProperty("java.version"));
    }

    @GetMapping("/auth/csrf")
    public CsrfVO csrf(CsrfToken token) {
        return new CsrfVO(token.getToken(), token.getHeaderName());
    }

    @GetMapping("/auth/me")
    public CurrentUserVO currentUser(@AuthenticationPrincipal ErpUser principal) {
        return new CurrentUserVO(
                principal.id(),
                principal.username(),
                principal.displayName(),
                principal.role(),
                "MySQL",
                accessPolicy.permissions(principal.role()));
    }

    @PostMapping("/auth/password")
    public SessionStatusVO changePassword(
            @AuthenticationPrincipal ErpUser principal,
            @Valid @RequestBody PasswordChangeRequest request) {
        return userService.changePassword(principal.id(), request);
    }
}
