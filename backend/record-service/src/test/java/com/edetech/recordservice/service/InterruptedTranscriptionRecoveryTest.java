package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.repository.RecordingRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
class InterruptedTranscriptionRecoveryTest {

    @Autowired RecordingRepository repository;
    @Autowired RecordingLifecycleService lifecycle;
    @MockitoBean TranscriptionAsyncService transcription;

    @Test
    @DisplayName("Au demarrage, relance les transcriptions interrompues et pas les autres")
    void resumesOnlyInterrupted() throws Exception {
        Long validated = recording("a");
        Long processing = recording("b");
        lifecycle.startProcessing(processing);
        Long done = recording("c");
        lifecycle.startProcessing(done);
        lifecycle.completeTranscription(done, new TranscriptionResult("Bonjour", 0.9));
        Thread.sleep(20);

        var restarted = new InterruptedTranscriptionRecovery(repository, lifecycle, transcription);
        Thread.sleep(20);
        Long recent = recording("d"); // depose apres le demarrage : deja pris en charge
        restarted.resume();

        verify(transcription).transcribeAsync(validated);
        verify(transcription).transcribeAsync(processing);
        verify(transcription, never()).transcribeAsync(done);
        verify(transcription, never()).transcribeAsync(recent);
        assertThat(repository.findById(processing).orElseThrow().getStatus()).isEqualTo(RecordingStatus.FAILED);
        assertThat(repository.findById(recent).orElseThrow().getStatus()).isEqualTo(RecordingStatus.VALIDATED);
    }

    private Long recording(String hash) {
        Recording recording = new Recording();
        recording.setUserId(9001L);
        recording.setLanguage("FR");
        recording.setFileName(hash + ".wav");
        recording.setFilePath("/tmp/" + hash);
        recording.setContentHash("recovery-" + hash);
        return lifecycle.createValidated(recording).getId();
    }
}
