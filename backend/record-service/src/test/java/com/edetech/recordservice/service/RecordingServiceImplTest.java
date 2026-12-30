package com.edetech.recordservice.service;

import com.edetech.recordservice.TestAudio;
import com.edetech.recordservice.config.RecordingRules;
import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.RecordingUpdateRequest;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingMode;
import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.entity.Transcript;
import com.edetech.recordservice.exception.InvalidRecordingException;
import com.edetech.recordservice.exception.RecordingNotFoundException;
import com.edetech.recordservice.exception.TranscriptNotReadyException;
import com.edetech.recordservice.repository.RecordingRepository;
import com.edetech.recordservice.repository.StatusHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de {@link RecordingServiceImpl}.
 *
 * <p>Toute dependance externe (repository, STT, publisher) est mockee via Mockito.
 * Le repertoire de stockage est un dossier temporaire JUnit 5 ({@link TempDir}).</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RecordingServiceImpl")
class RecordingServiceImplTest {

    @Mock private RecordingRepository       recordingRepository;
    @Mock private StatusHistoryRepository   historyRepository;
    @Mock private RecordingLifecycleService lifecycle;
    @Mock private TranscriptionAsyncService transcriptionAsyncService;

    @TempDir Path tempDir;

    private RecordingServiceImpl service;

    @BeforeEach
    void setUp() {
        var rule = new RecordingRules.Rule(1, 300, 0, false);
        var rules = new RecordingRules(Map.of(
                RecordingMode.TRAINING, rule, RecordingMode.SIMULATION, rule, RecordingMode.EXAM, rule));
        service = new RecordingServiceImpl(recordingRepository, historyRepository, lifecycle,
                transcriptionAsyncService, new AudioDecoder(), rules, tempDir.toString());
    }

    // ── update() ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("update()")
    class Update {

        @Test
        @DisplayName("Seuls les champs fournis sont modifies")
        void update_onlyLanguage_keepsFileName() {
            Recording existing = buildRecording(1L, RecordingStatus.TRANSCRIBED);
            String originalName = existing.getFileName();
            given(recordingRepository.findByIdForUpdate(1L)).willReturn(Optional.of(existing));
            given(recordingRepository.save(existing)).willReturn(existing);

            RecordingResponse response = service.update(1L, new RecordingUpdateRequest(null, "en"));

            assertThat(response.language()).isEqualTo("EN");
            assertThat(response.fileName()).isEqualTo(originalName);
        }

        @Test
        @DisplayName("Langue, extension ou corps vide invalides lancent InvalidRecordingException")
        void update_invalid_throws() {
            given(recordingRepository.findByIdForUpdate(1L))
                    .willReturn(Optional.of(buildRecording(1L, RecordingStatus.UPLOADED)));

            for (RecordingUpdateRequest request : List.of(
                    new RecordingUpdateRequest(null, "DE"),
                    new RecordingUpdateRequest("notes.pdf", null),
                    new RecordingUpdateRequest(null, null))) {
                assertThatThrownBy(() -> service.update(1L, request))
                        .isInstanceOf(InvalidRecordingException.class);
            }
            verify(recordingRepository, never()).save(any());
        }
    }

    // ── upload() ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("upload()")
    class Upload {

        @Test
        @DisplayName("Fichier WAV valide retourne RecordingResponse avec statut VALIDATED")
        void upload_validWav_returnsValidatedResponse() {
            MockMultipartFile file = TestAudio.wav(2, 1);
            Recording saved = buildRecording(1L, RecordingStatus.VALIDATED);
            given(lifecycle.createValidated(any())).willReturn(saved);

            RecordingResponse response = service.upload(file, 42L, "FR", RecordingMode.TRAINING, null);

            assertThat(response.status()).isEqualTo(RecordingStatus.VALIDATED);
            assertThat(response.userId()).isEqualTo(42L);
            assertThat(response.language()).isEqualTo("FR");
            verify(transcriptionAsyncService).transcribeAsync(1L);
        }

        @Test
        @DisplayName("Langue en minuscule est normalisee en majuscule")
        void upload_lowercaseLanguage_isNormalized() {
            given(lifecycle.createValidated(any())).willAnswer(call -> call.getArgument(0));

            RecordingResponse response = service.upload(TestAudio.wav(2, 1), 1L, "fr", RecordingMode.TRAINING, null);

            assertThat(response.language()).isEqualTo("FR");
        }

        @ParameterizedTest(name = "Extension refusee : {0}")
        @ValueSource(strings = {"test.pdf", "test.exe", "test.txt", "test"})
        @DisplayName("Extension non supportee lance InvalidRecordingException")
        void upload_unsupportedExtension_throws(String filename) {
            MockMultipartFile file = new MockMultipartFile(
                    "file", filename, "application/octet-stream", new byte[]{1, 2, 3}
            );
            assertThatThrownBy(() -> service.upload(file, 1L, "FR", RecordingMode.TRAINING, null))
                    .isInstanceOf(InvalidRecordingException.class)
                    .hasMessageContaining("Formats acceptes");
        }

        @Test
        @DisplayName("Fichier vide lance InvalidRecordingException")
        void upload_emptyFile_throws() {
            MockMultipartFile empty = new MockMultipartFile("file", "audio.wav", "audio/wav", new byte[0]);
            assertThatThrownBy(() -> service.upload(empty, 1L, "FR", RecordingMode.TRAINING, null))
                    .isInstanceOf(InvalidRecordingException.class);
        }

        @Test
        @DisplayName("Langue invalide lance InvalidRecordingException")
        void upload_invalidLanguage_throws() {
            assertThatThrownBy(() -> service.upload(wavFile("audio.wav", 10), 1L, "DE", RecordingMode.TRAINING, null))
                    .isInstanceOf(InvalidRecordingException.class)
                    .hasMessageContaining("FR ou EN");
        }

        @Test
        @DisplayName("userId = 0 lance InvalidRecordingException")
        void upload_zeroUserId_throws() {
            assertThatThrownBy(() -> service.upload(wavFile("audio.wav", 10), 0L, "FR", RecordingMode.TRAINING, null))
                    .isInstanceOf(InvalidRecordingException.class)
                    .hasMessageContaining("userId");
        }

        @Test
        @DisplayName("Fichier de plus de 10 Mo lance InvalidRecordingException")
        void upload_fileTooLarge_throws() {
            byte[] bigContent = new byte[10 * 1024 * 1024 + 1];
            MockMultipartFile file = new MockMultipartFile("file", "big.wav", "audio/wav", bigContent);
            assertThatThrownBy(() -> service.upload(file, 1L, "FR", RecordingMode.TRAINING, null))
                    .isInstanceOf(InvalidRecordingException.class)
                    .hasMessageContaining("10 Mo");
        }
    }

    // ── get() ─────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("get()")
    class Get {

        @Test
        @DisplayName("ID existant retourne RecordingResponse")
        void get_existingId_returnsResponse() {
            Recording recording = buildRecording(5L, RecordingStatus.TRANSCRIBED);
            given(recordingRepository.findById(5L)).willReturn(Optional.of(recording));

            RecordingResponse response = service.get(5L);

            assertThat(response.id()).isEqualTo(5L);
            assertThat(response.status()).isEqualTo(RecordingStatus.TRANSCRIBED);
        }

        @Test
        @DisplayName("ID inexistant lance RecordingNotFoundException")
        void get_unknownId_throwsNotFound() {
            given(recordingRepository.findById(99L)).willReturn(Optional.empty());
            assertThatThrownBy(() -> service.get(99L))
                    .isInstanceOf(RecordingNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    // ── transcript() ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("transcript()")
    class TranscriptTest {

        @Test
        @DisplayName("Statut TRANSCRIBED retourne TranscriptResponse")
        void transcript_readyRecording_returnsTranscript() {
            Recording recording = buildRecording(1L, RecordingStatus.TRANSCRIBED);
            Transcript transcript = buildTranscript(recording);
            recording.setTranscript(transcript);
            given(recordingRepository.findById(1L)).willReturn(Optional.of(recording));

            TranscriptResponse response = service.transcript(1L);

            assertThat(response.text()).isEqualTo("Bonjour.");
            assertThat(response.confidence()).isEqualTo(0.95);
        }

        @ParameterizedTest(name = "Statut {0} -> 409")
        @ValueSource(strings = {"VALIDATED", "PROCESSING", "FAILED"})
        @DisplayName("Transcription non terminee lance TranscriptNotReadyException")
        void transcript_notReady_throws(String statusName) {
            Recording recording = buildRecording(1L, RecordingStatus.valueOf(statusName));
            given(recordingRepository.findById(1L)).willReturn(Optional.of(recording));

            assertThatThrownBy(() -> service.transcript(1L))
                    .isInstanceOf(TranscriptNotReadyException.class);
        }
    }

    // ── list() ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("list()")
    class ListTest {

        @Test
        @DisplayName("Retourne la page d'enregistrements de l'utilisateur")
        void list_returnsPagedResponse() {
            Recording r1 = buildRecording(1L, RecordingStatus.UPLOADED);
            Recording r2 = buildRecording(2L, RecordingStatus.TRANSCRIBED);
            PageRequest pageable = PageRequest.of(0, 20);
            given(recordingRepository.findByUserId(42L, pageable))
                    .willReturn(new PageImpl<>(List.of(r1, r2)));

            var page = service.list(42L, pageable);

            assertThat(page.getTotalElements()).isEqualTo(2);
        }
    }

    // ── delete() ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("Suppression d'un enregistrement existant appelle le repository")
        void delete_existing_deletesFromRepository() {
            Recording recording = buildRecording(3L, RecordingStatus.UPLOADED);
            recording.setFilePath(tempDir.resolve("ghost.wav").toString()); // fichier absent
            given(recordingRepository.findByIdForUpdate(3L)).willReturn(Optional.of(recording));

            service.delete(3L);

            verify(recordingRepository).delete(recording);
        }

        @Test
        @DisplayName("ID inexistant lance RecordingNotFoundException")
        void delete_unknownId_throws() {
            given(recordingRepository.findByIdForUpdate(99L)).willReturn(Optional.empty());
            assertThatThrownBy(() -> service.delete(99L))
                    .isInstanceOf(RecordingNotFoundException.class);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private MockMultipartFile wavFile(String filename, int sizeKb) {
        return new MockMultipartFile("file", filename, "audio/wav", new byte[sizeKb * 1024]);
    }

    private Recording buildRecording(Long id, RecordingStatus status) {
        Recording r = new Recording();
        ReflectionTestUtils.setField(r, "id", id);
        r.setUserId(42L);
        r.setLanguage("FR");
        r.setFileName("oral_exam.wav");
        r.setFilePath(tempDir.resolve("oral_exam.wav").toString());
        r.setStatus(status);
        ReflectionTestUtils.setField(r, "createdAt", LocalDateTime.now());
        return r;
    }

    private Transcript buildTranscript(Recording recording) {
        Transcript t = new Transcript();
        ReflectionTestUtils.setField(t, "id", 10L);
        t.setRecording(recording);
        t.setText("Bonjour.");
        t.setConfidence(0.95);
        ReflectionTestUtils.setField(t, "createdAt", LocalDateTime.now());
        return t;
    }
}
