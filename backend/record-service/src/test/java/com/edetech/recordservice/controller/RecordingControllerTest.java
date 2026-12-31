package com.edetech.recordservice.controller;

import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.entity.RecordingMode;
import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.exception.GlobalExceptionHandler;
import com.edetech.recordservice.exception.RecordingNotFoundException;
import com.edetech.recordservice.exception.TranscriptNotReadyException;
import com.edetech.recordservice.repository.RecordingRepository;
import com.edetech.recordservice.security.RecordingAccess;
import com.edetech.recordservice.security.SecurityConfig;
import com.edetech.recordservice.service.RecordingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static com.edetech.recordservice.TestTokens.apprenant;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de la couche HTTP du {@link RecordingController}.
 *
 * <p>Utilise {@link WebMvcTest} pour tester uniquement la couche web
 * (routage, sérialisation JSON, codes HTTP) sans charger toute l'application.</p>
 */
@WebMvcTest(RecordingController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, RecordingAccess.class})
@org.springframework.boot.context.properties.EnableConfigurationProperties(
        com.edetech.recordservice.config.RecordingRules.class)
@DisplayName("RecordingController — Tests Web MVC")
class RecordingControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean  RecordingService recordingService;
    @MockBean  RecordingRepository recordingRepository;
    @MockBean  JwtDecoder jwtDecoder;

    private static final LocalDateTime NOW = LocalDateTime.now();

    // ─────────────────────────────────────────────────────────────────────────
    // POST /api/recordings
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/recordings")
    class PostRecordings {

        @Test
        @DisplayName("✅ Upload valide → 201 Created avec le body JSON")
        void upload_valid_returns201() throws Exception {
            RecordingResponse body = response(1L, RecordingStatus.UPLOADED);
            given(recordingService.upload(any(), eq(42L), eq("FR"), eq(RecordingMode.TRAINING), isNull())).willReturn(body);

            mockMvc.perform(multipart("/api/recordings")
                            .file(wavFile()).with(apprenant(42))
                            .param("language", "FR"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("UPLOADED"))
                    .andExpect(jsonPath("$.language").value("FR"));
        }

        @Test
        @DisplayName("Parametre language manquant retourne 400 Bad Request")
        void upload_missingLanguage_returns400() throws Exception {
            // Spring lance MissingServletRequestParameterException si 'language' est absent
            mockMvc.perform(multipart("/api/recordings")
                            .file(wavFile()).with(apprenant(42)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/recordings/{id}
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/recordings/{id}")
    class GetRecording {

        @Test
        @DisplayName("✅ ID existant → 200 OK")
        void get_existing_returns200() throws Exception {
            given(recordingService.get(1L)).willReturn(response(1L, RecordingStatus.TRANSCRIBED));

            mockMvc.perform(get("/api/recordings/1").with(apprenant(42)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("TRANSCRIBED"));
        }

        @Test
        @DisplayName("❌ ID inexistant → 404 Not Found avec code d'erreur")
        void get_unknown_returns404() throws Exception {
            given(recordingService.get(99L)).willThrow(new RecordingNotFoundException(99L));

            mockMvc.perform(get("/api/recordings/99").with(apprenant(42)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("RECORDING_NOT_FOUND"))
                    .andExpect(jsonPath("$.message").value(containsString("99")));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/recordings/{id}/transcript
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/recordings/{id}/transcript")
    class GetTranscript {

        @Test
        @DisplayName("✅ Transcription prête → 200 OK avec le texte")
        void transcript_ready_returns200() throws Exception {
            TranscriptResponse body = new TranscriptResponse(10L, 1L, "Bonjour.", 0.95, NOW);
            given(recordingService.transcript(1L)).willReturn(body);

            mockMvc.perform(get("/api/recordings/1/transcript").with(apprenant(42)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.text").value("Bonjour."))
                    .andExpect(jsonPath("$.confidence").value(0.95));
        }

        @Test
        @DisplayName("❌ Transcription non prête → 409 Conflict avec statut courant")
        void transcript_notReady_returns409() throws Exception {
            given(recordingService.transcript(2L))
                    .willThrow(new TranscriptNotReadyException(RecordingStatus.PROCESSING));

            mockMvc.perform(get("/api/recordings/2/transcript").with(apprenant(42)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error").value("TRANSCRIPT_NOT_READY"))
                    .andExpect(jsonPath("$.currentStatus").value("PROCESSING"));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/recordings?userId=…
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/recordings")
    class ListRecordings {

        @Test
        @DisplayName("✅ Liste paginée → 200 OK")
        void list_returns200() throws Exception {
            given(recordingService.list(eq(42L), any()))
                    .willReturn(new PageImpl<>(List.of(
                            response(1L, RecordingStatus.UPLOADED),
                            response(2L, RecordingStatus.TRANSCRIBED)
                    )));

            mockMvc.perform(get("/api/recordings").with(apprenant(42)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.content", hasSize(2)));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PATCH /api/recordings/{id}
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("PATCH /api/recordings/{id}")
    class PatchRecording {

        @Test
        @DisplayName("✅ Modification valide → 200 OK")
        void patch_valid_returns200() throws Exception {
            given(recordingService.update(eq(1L), any()))
                    .willReturn(response(1L, RecordingStatus.TRANSCRIBED));

            mockMvc.perform(patch("/api/recordings/1").with(apprenant(42))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"language\":\"FR\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1));
        }

        @Test
        @DisplayName("❌ ID inexistant → 404 Not Found")
        void patch_unknown_returns404() throws Exception {
            given(recordingService.update(eq(99L), any())).willThrow(new RecordingNotFoundException(99L));

            mockMvc.perform(patch("/api/recordings/99").with(apprenant(42))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"language\":\"EN\"}"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("❌ JSON invalide → 400 Bad Request")
        void patch_malformedJson_returns400() throws Exception {
            mockMvc.perform(patch("/api/recordings/1").with(apprenant(42))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DELETE /api/recordings/{id}
    // ─────────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /api/recordings/{id}")
    class DeleteRecording {

        @Test
        @DisplayName("✅ Suppression réussie → 204 No Content")
        void delete_existing_returns204() throws Exception {
            mockMvc.perform(delete("/api/recordings/1").with(apprenant(42)))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("❌ ID inexistant → 404 Not Found")
        void delete_unknown_returns404() throws Exception {
            doThrow(new RecordingNotFoundException(99L)).when(recordingService).delete(99L);

            mockMvc.perform(delete("/api/recordings/99").with(apprenant(42)))
                    .andExpect(status().isNotFound());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private MockMultipartFile wavFile() {
        return new MockMultipartFile("file", "oral_exam.wav", "audio/wav", new byte[1024]);
    }

    private RecordingResponse response(Long id, RecordingStatus status) {
        return new RecordingResponse(id, 42L, "FR", "oral_exam.wav", 12, status,
                RecordingMode.TRAINING, null, null, false, null, false, null, NOW);
    }
}
