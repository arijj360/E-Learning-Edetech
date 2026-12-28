package com.edetech.recordservice.security;

import com.edetech.recordservice.config.RecordingRules;
import com.edetech.recordservice.controller.RecordingController;
import com.edetech.recordservice.exception.GlobalExceptionHandler;
import com.edetech.recordservice.repository.RecordingRepository;
import com.edetech.recordservice.service.RecordingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.edetech.recordservice.TestTokens.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Qui a le droit de faire quoi : authentification, rôles et propriétaire. */
@WebMvcTest(RecordingController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, RecordingAccess.class})
@EnableConfigurationProperties(RecordingRules.class)
class RecordingSecurityTest {

    private static final String ONE = "/api/recordings/1";

    @Autowired MockMvc mvc;
    @MockitoBean RecordingService recordingService;
    @MockitoBean RecordingRepository recordingRepository;
    @MockitoBean JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        given(recordingRepository.findOwnerId(1L)).willReturn(Optional.of(42L));
    }

    @Test
    @DisplayName("Sans token : 401 en JSON partout")
    void noToken() throws Exception {
        mvc.perform(get(ONE)).andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
        for (var request : List.of(get("/api/recordings"), get("/api/recordings/rules"), upload(),
                patch(ONE), delete(ONE), post(ONE + "/retry"), post(ONE + "/analyzed"))) {
            mvc.perform(request).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(recordingService);
    }

    @Test
    @DisplayName("Token invalide : 401")
    void badToken() throws Exception {
        given(jwtDecoder.decode("faux")).willThrow(new BadJwtException("signature invalide"));
        mvc.perform(get(ONE).header(HttpHeaders.AUTHORIZATION, "Bearer faux"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("Un vrai token Keycloak est converti : roles de realm_access et claim user_id")
    void keycloakToken() throws Exception {
        given(jwtDecoder.decode("ok")).willReturn(Jwt.withTokenValue("ok").header("alg", "RS256").subject("uuid")
                .claim("realm_access", Map.of("roles", List.of("offline_access", "APPRENANT")))
                .claim("user_id", 42L).build());
        mvc.perform(get(ONE).header(HttpHeaders.AUTHORIZATION, "Bearer ok")).andExpect(status().isOk());
        assertThat(SecurityConfig.realmRoles(Jwt.withTokenValue("x").header("alg", "RS256").subject("s").build()))
                .isEmpty();
    }

    @Test
    @DisplayName("Un apprenant n'accede pas aux enregistrements d'un autre")
    void otherOwner() throws Exception {
        for (var request : List.of(get(ONE), get(ONE + "/transcript"), get(ONE + "/history"),
                delete(ONE), post(ONE + "/retry"),
                patch(ONE).contentType("application/json").content("{\"language\":\"EN\"}"))) {
            mvc.perform(request.with(apprenant(43))).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error").value("FORBIDDEN"));
        }
        mvc.perform(get("/api/recordings").param("userId", "42").with(apprenant(43)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(recordingService);
    }

    @Test
    @DisplayName("Le proprietaire vient du token, pas du parametre userId")
    void ownerComesFromToken() throws Exception {
        mvc.perform(upload().param("userId", "42").with(apprenant(43))).andExpect(status().isCreated());
        verify(recordingService).upload(any(), eq(43L), eq("FR"), any(), any());

        mvc.perform(get("/api/recordings").with(apprenant(43))).andExpect(status().isOk());
        verify(recordingService).list(eq(43L), any());
    }

    @Test
    @DisplayName("Un formateur consulte tout mais ne modifie rien")
    void formateurIsReadOnly() throws Exception {
        mvc.perform(get(ONE).with(formateur())).andExpect(status().isOk());
        mvc.perform(get("/api/recordings").param("userId", "42").with(formateur())).andExpect(status().isOk());
        mvc.perform(get("/api/recordings").with(formateur())).andExpect(status().isBadRequest());
        for (var request : List.of(upload(), delete(ONE), patch(ONE), post(ONE + "/retry"))) {
            mvc.perform(request.with(formateur())).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("Un etablissement ne voit que les regles")
    void etablissement403() throws Exception {
        mvc.perform(get(ONE).with(etablissement())).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
        mvc.perform(get("/api/recordings/rules").with(etablissement())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("/analyzed est reserve au role SERVICE, qui n'a acces a rien d'autre")
    void analyzedIsInternal() throws Exception {
        mvc.perform(post(ONE + "/analyzed").with(service())).andExpect(status().isOk());
        mvc.perform(post(ONE + "/analyzed").with(apprenant(42))).andExpect(status().isForbidden());
        mvc.perform(post(ONE + "/analyzed").with(formateur())).andExpect(status().isForbidden());
        mvc.perform(get(ONE).with(service())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Apprenant sans claim user_id : 403")
    void missingUserId() throws Exception {
        mvc.perform(get(ONE).with(withRole("APPRENANT"))).andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder upload() {
        return multipart("/api/recordings")
                .file(new MockMultipartFile("file", "a.wav", "audio/wav", new byte[10]))
                .param("language", "FR");
    }
}
