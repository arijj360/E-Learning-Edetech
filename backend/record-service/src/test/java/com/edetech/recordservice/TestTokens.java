package com.edetech.recordservice;

import com.edetech.recordservice.security.RecordingAccess;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/** Utilisateurs Keycloak simulés, pour tester sans serveur Keycloak. */
public final class TestTokens {

    private TestTokens() {}

    public static JwtRequestPostProcessor apprenant(long userId) {
        return user("APPRENANT", userId);
    }

    public static JwtRequestPostProcessor formateur() {
        return user("FORMATEUR", 1);
    }

    public static JwtRequestPostProcessor etablissement() {
        return user("ETABLISSEMENT", 2);
    }

    public static JwtRequestPostProcessor service() {
        return withRole("SERVICE");
    }

    public static JwtRequestPostProcessor withRole(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static JwtRequestPostProcessor user(String role, long userId) {
        return withRole(role).jwt(token -> token.claim(RecordingAccess.USER_ID_CLAIM, userId));
    }
}
