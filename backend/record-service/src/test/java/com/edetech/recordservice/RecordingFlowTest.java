package com.edetech.recordservice;

import com.edetech.recordservice.service.FeedbackValidatedEvent;
import com.edetech.recordservice.service.FeedbackValidatedListener;
import com.edetech.recordservice.service.RecordingEventPublisher;
import com.edetech.recordservice.service.RecordingLifecycleService;
import com.edetech.recordservice.service.SpeechToTextClient;
import com.edetech.recordservice.service.TranscriptionResult;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.edetech.recordservice.TestTokens.apprenant;
import static com.edetech.recordservice.TestTokens.service;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Règles métier vérifiées de bout en bout : HTTP, base H2 et traitement asynchrone réels. */
@SpringBootTest(properties = "recording.events.retry-delay-ms=300")
@AutoConfigureMockMvc
class RecordingFlowTest {

    private static final AtomicInteger SEED = new AtomicInteger();
    private static final AtomicInteger USER = new AtomicInteger(1000);

    @Autowired MockMvc mvc;
    @Autowired RecordingLifecycleService lifecycle;
    @MockitoBean SpeechToTextClient speechToText;
    @MockitoBean RecordingEventPublisher publisher;

    private long userId;

    @BeforeEach
    void setUp() {
        userId = USER.incrementAndGet();
        given(speechToText.transcribe(any(), any())).willReturn(new TranscriptionResult("Bonjour", 0.9));
    }

    @Test
    @DisplayName("Cycle complet : depose, valide, en cours, transcrit, analyse")
    void fullLifecycle() throws Exception {
        long id = created(upload(audio(2), "TRAINING", null)
                .andExpect(jsonPath("$.status").value("VALIDATED"))
                .andExpect(jsonPath("$.durationSeconds").value(2)));
        awaitStatus(id, "TRANSCRIBED");

        mvc.perform(post("/api/recordings/{id}/analyzed", id).with(service()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ANALYZED"));
        mvc.perform(get("/api/recordings/{id}/history", id).with(apprenant(userId))).andExpect(jsonPath("$[*].to",
                contains("UPLOADED", "VALIDATED", "PROCESSING", "TRANSCRIBED", "ANALYZED")));
        mvc.perform(get("/api/recordings/{id}/transcript", id).with(apprenant(userId))).andExpect(jsonPath("$.text").value("Bonjour"));
        mvc.perform(post("/api/recordings/{id}/analyzed", id).with(service()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    @DisplayName("PROCESSING est visible et bloque la suppression")
    void processingIsVisible() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        given(speechToText.transcribe(any(), any())).willAnswer(call -> {
            release.await(10, TimeUnit.SECONDS);
            return new TranscriptionResult("ok", 1);
        });
        long id = created(upload(audio(2), "TRAINING", null));
        try {
            awaitStatus(id, "PROCESSING");
            mvc.perform(delete("/api/recordings/{id}", id).with(apprenant(userId))).andExpect(status().isConflict());
            mvc.perform(post("/api/recordings/{id}/analyzed", id).with(service())).andExpect(status().isConflict());
        } finally {
            release.countDown();
        }
        awaitStatus(id, "TRANSCRIBED");
        mvc.perform(delete("/api/recordings/{id}", id).with(apprenant(userId))).andExpect(status().isNoContent());
        mvc.perform(get("/api/recordings/{id}", id).with(apprenant(userId))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un doublon est refuse pour le meme utilisateur seulement")
    void duplicateIsRejected() throws Exception {
        MockMultipartFile file = audio(2);
        created(upload(file, "TRAINING", null));
        upload(file, "SIMULATION", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RECORDING"));
        userId = USER.incrementAndGet();
        created(upload(file, "TRAINING", null));
    }

    @Test
    @DisplayName("Duree, contenu et mode invalides retournent 400")
    void invalidUploads() throws Exception {
        upload(audio(0.5), "TRAINING", null).andExpect(status().isBadRequest());
        upload(audio(2), "SIMULATION", null).andExpect(status().isBadRequest());
        upload(audio(29), "EXAM", "1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("entre 30 et 120")));
        upload(audio(121), "EXAM", "1").andExpect(status().isBadRequest());
        upload(audio(40), "EXAM", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("sessionId")));
        upload(new MockMultipartFile("file", "faux.wav", "audio/wav", "%PDF-1.7 pas un audio".getBytes()),
                "TRAINING", null).andExpect(status().isBadRequest());
        upload(audio(2), "INCONNU", null).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("EXAM : 2 tentatives par session, puis refus ; enregistrement verrouille")
    void examRules() throws Exception {
        long id = created(upload(audio(40), "EXAM", "7")
                .andExpect(jsonPath("$.attemptNumber").value(1)).andExpect(jsonPath("$.locked").value(true)));
        created(upload(audio(40), "EXAM", "7").andExpect(jsonPath("$.attemptNumber").value(2)));
        upload(audio(40), "EXAM", "7").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ATTEMPTS_EXHAUSTED"));
        created(upload(audio(40), "EXAM", "8"));

        mvc.perform(delete("/api/recordings/{id}", id).with(apprenant(userId))).andExpect(status().isLocked());
        mvc.perform(patch("/api/recordings/{id}", id).with(apprenant(userId)).contentType("application/json")
                .content("{\"language\":\"EN\"}")).andExpect(status().isLocked());
    }

    @Test
    @DisplayName("Echec de transcription : FAILED avec la cause, puis relance reussie")
    void failureThenRetry() throws Exception {
        given(speechToText.transcribe(any(), any())).willThrow(new IllegalStateException("moteur en panne"));
        long id = created(upload(audio(2), "TRAINING", null));
        awaitStatus(id, "FAILED");
        mvc.perform(get("/api/recordings/{id}", id).with(apprenant(userId)))
                .andExpect(jsonPath("$.failureReason").value("moteur en panne"));

        org.mockito.Mockito.doReturn(new TranscriptionResult("ok", 1)).when(speechToText).transcribe(any(), any());
        mvc.perform(post("/api/recordings/{id}/retry", id).with(apprenant(userId))).andExpect(status().isAccepted());
        awaitStatus(id, "TRANSCRIBED");
        mvc.perform(post("/api/recordings/{id}/retry", id).with(apprenant(userId))).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Broker arrete : l'evenement est renvoye automatiquement")
    void eventIsRetried() throws Exception {
        willThrow(new IllegalStateException("broker arrete")).willDoNothing()
                .given(publisher).publishRecordingTranscribed(any());
        long id = created(upload(audio(2), "TRAINING", null));

        verify(publisher, timeout(5000).atLeast(2)).publishRecordingTranscribed(argThat(
                event -> event != null && event.recordingId() == id && event.text().equals("Bonjour")));
        for (int i = 0; i < 50 && !(boolean) JsonPath.read(json(id), "$.eventPublished"); i++) Thread.sleep(50);
        mvc.perform(get("/api/recordings/{id}", id).with(apprenant(userId))).andExpect(jsonPath("$.eventPublished").value(true));
    }

    @Test
    @DisplayName("Feedback du formateur : enregistre, ajustable, ignore s'il ne correspond pas")
    void feedbackValidated() throws Exception {
        FeedbackValidatedListener listener = new FeedbackValidatedListener(lifecycle);
        long id = created(upload(audio(2), "TRAINING", null)
                .andExpect(jsonPath("$.feedbackStatus").isEmpty()));
        awaitStatus(id, "TRANSCRIBED");

        listener.onFeedbackValidated(new FeedbackValidatedEvent(1L, id, userId, "AUTO_GENERATED", 10.0));
        listener.onFeedbackValidated(new FeedbackValidatedEvent(1L, id, userId + 1, "VALIDATED", 10.0));
        listener.onFeedbackValidated(new FeedbackValidatedEvent(1L, 999_999L, userId, "VALIDATED", 10.0));
        expectFeedback(id, null);

        listener.onFeedbackValidated(new FeedbackValidatedEvent(1L, id, userId, "VALIDATED", 10.0));
        listener.onFeedbackValidated(new FeedbackValidatedEvent(1L, id, userId, "VALIDATED", 10.0));
        expectFeedback(id, "VALIDATED");
        listener.onFeedbackValidated(new FeedbackValidatedEvent(1L, id, userId, "ADJUSTED", 12.0));
        expectFeedback(id, "ADJUSTED");
        awaitStatus(id, "TRANSCRIBED"); // le cycle de vie n'est pas touche
    }

    private void expectFeedback(long id, String expected) throws Exception {
        org.assertj.core.api.Assertions.assertThat((String) JsonPath.read(json(id), "$.feedbackStatus")).isEqualTo(expected);
    }

    private MockMultipartFile audio(double seconds) {
        return TestAudio.wav(seconds, SEED.incrementAndGet());
    }

    private ResultActions upload(MockMultipartFile file, String mode, String sessionId) throws Exception {
        var request = multipart("/api/recordings").file(file)
                .with(apprenant(userId)).param("language", "FR").param("mode", mode);
        if (sessionId != null) request.param("sessionId", sessionId);
        return mvc.perform(request);
    }

    private long created(ResultActions result) throws Exception {
        String body = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private String json(long id) throws Exception {
        return mvc.perform(get("/api/recordings/{id}", id).with(apprenant(userId))).andReturn().getResponse().getContentAsString();
    }

    private void awaitStatus(long id, String expected) throws Exception {
        for (int i = 0; i < 100 && !expected.equals(JsonPath.read(json(id), "$.status")); i++) Thread.sleep(50);
        mvc.perform(get("/api/recordings/{id}", id).with(apprenant(userId))).andExpect(jsonPath("$.status").value(expected));
    }
}
