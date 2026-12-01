package com.academic.studentdetailsmodify.auth.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.academic.studentdetailsmodify.common.InvalidRequestException;
import com.academic.studentdetailsmodify.common.ConflictException;
import com.academic.studentdetailsmodify.auth.security.AppOidcUser;
import com.academic.studentdetailsmodify.student.service.StudentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.stereotype.Service;

@Service
public class GoogleOidcUserService extends OidcUserService {

    private final StudentService studentService;
    private final String adminEmail;
    private final String studentEmail;

    public GoogleOidcUserService(
            StudentService studentService,
            @Value("${app.auth.admin-email}") String adminEmail,
            @Value("${app.auth.student-email}") String studentEmail) {
        this.studentService = studentService;
        this.adminEmail = normalize(adminEmail);
        this.studentEmail = normalize(studentEmail);
        if (this.adminEmail.equals(this.studentEmail)) {
            throw new IllegalStateException("Admin and Normal User Google accounts must be different.");
        }
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        String email = oidcUser.getEmail();
        if (email == null || !Boolean.TRUE.equals(oidcUser.getEmailVerified())) {
            throw authenticationFailure("A verified Google email address is required.");
        }

        Long linkedStudentId = studentService.findLinkedGoogleIdentity(oidcUser.getSubject());
        List<GrantedAuthority> authorities = new ArrayList<>(oidcUser.getAuthorities());
        if (linkedStudentId != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_STUDENT"));
            return new AppOidcUser(authorities, oidcUser, linkedStudentId);
        }
        if (normalize(email).equals(adminEmail)) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            return new AppOidcUser(authorities, oidcUser, null);
        }
        if (!normalize(email).equals(studentEmail)) {
            throw authenticationFailure("This Google account is not authorized to use the application.");
        }

        try {
            Long studentId = studentService.findOrBindGoogleIdentity(email, oidcUser.getSubject());
            authorities.add(new SimpleGrantedAuthority("ROLE_STUDENT"));
            return new AppOidcUser(authorities, oidcUser, studentId);
        } catch (InvalidRequestException | ConflictException | DataIntegrityViolationException exception) {
            throw authenticationFailure(exception.getMessage());
        }
    }

    private OAuth2AuthenticationException authenticationFailure(String message) {
        return new OAuth2AuthenticationException(new OAuth2Error("access_denied"), message);
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
