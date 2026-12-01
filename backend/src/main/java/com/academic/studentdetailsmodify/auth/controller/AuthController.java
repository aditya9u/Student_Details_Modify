package com.academic.studentdetailsmodify.auth.controller;

import com.academic.studentdetailsmodify.auth.dto.AuthResponse;
import com.academic.studentdetailsmodify.auth.security.AppOidcUser;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/me")
    public AuthResponse currentUser(
            Authentication authentication,
            @AuthenticationPrincipal OidcUser principal) {
        String role = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))
                        ? "ADMIN"
                        : "STUDENT";
        Long studentId = principal instanceof AppOidcUser appUser ? appUser.getStudentId() : null;
        return new AuthResponse(principal.getEmail(), role, studentId);
    }

    @GetMapping("/csrf")
    public CsrfResponse csrfToken(CsrfToken csrfToken) {
        return new CsrfResponse(csrfToken.getToken());
    }

    public record CsrfResponse(String token) {
    }
}
