package com.academic.studentdetailsmodify.auth.security;

import java.util.Collection;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

public class AppOidcUser extends DefaultOidcUser {

    private final Long studentId;

    public AppOidcUser(Collection<? extends GrantedAuthority> authorities, OidcUser oidcUser, Long studentId) {
        super(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo(), "sub");
        this.studentId = studentId;
    }

    public Long getStudentId() {
        return studentId;
    }
}
