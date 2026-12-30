package tn.esprit.spring.examcontentservice.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Regles d'acces du profil "keycloak", sans serveur Keycloak : le token de test est le nom du role. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "keycloak"})
class SecurityConfigTest {

    private static final String TOPIC = """
            {"title":"T","prompt":"P","level":"B2","language":"en","format":"MONOLOGUE"}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void fakeTokens() {
        when(jwtDecoder.decode(anyString())).thenAnswer(call -> Jwt.withTokenValue(call.getArgument(0))
                .header("alg", "none").subject("test")
                .claim("realm_access", Map.of("roles", List.of(call.<String>getArgument(0)))).build());
    }

    @Test
    void withoutTokenOnlyDocsAreOpen() throws Exception {
        mvc.perform(get("/api/topics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/grids")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void everyRoleCanRead() throws Exception {
        for (String role : List.of("APPRENANT", "FORMATEUR", "ETABLISSEMENT")) {
            mvc.perform(get("/api/topics").header("Authorization", "Bearer " + role)).andExpect(status().isOk());
            mvc.perform(get("/api/grids").header("Authorization", "Bearer " + role)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/topics").header("Authorization", "Bearer AUTRE")).andExpect(status().isForbidden());
    }

    @Test
    void onlyFormateurCanWrite() throws Exception {
        for (String role : List.of("APPRENANT", "ETABLISSEMENT")) {
            mvc.perform(post("/api/topics").header("Authorization", "Bearer " + role)
                    .contentType(MediaType.APPLICATION_JSON).content(TOPIC)).andExpect(status().isForbidden());
            mvc.perform(delete("/api/grids/999").header("Authorization", "Bearer " + role))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/topics").header("Authorization", "Bearer FORMATEUR")
                .contentType(MediaType.APPLICATION_JSON).content(TOPIC)).andExpect(status().isCreated());
        mvc.perform(delete("/api/grids/999").header("Authorization", "Bearer FORMATEUR"))
                .andExpect(status().isNotFound());
    }
}
