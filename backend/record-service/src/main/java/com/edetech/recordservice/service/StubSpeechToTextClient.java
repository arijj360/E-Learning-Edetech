package com.edetech.recordservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Implémentation bouchon (stub) du client Speech-to-Text.
 *
 * <p>Utilisée en développement et en tests. Simule un délai de traitement
 * configurable via {@code recording.transcription.stub-delay-ms} puis retourne
 * un texte fictif avec un score de confiance aléatoire.</p>
 *
 * <p>Activée avec {@code recording.transcription.engine=stub}. Par défaut, c'est
 * {@link VoskSpeechToTextClient} qui est utilisé.</p>
 */
@Component
@ConditionalOnProperty(name = "recording.transcription.engine", havingValue = "stub")
public class StubSpeechToTextClient implements SpeechToTextClient {

    private final long stubDelayMs;

    public StubSpeechToTextClient(
            @Value("${recording.transcription.stub-delay-ms:2000}") long stubDelayMs) {
        this.stubDelayMs = stubDelayMs;
    }

    @Override
    public TranscriptionResult transcribe(String filePath, String language) {
        simulateProcessingTime();

        String fileName = Path.of(filePath).getFileName().toString();
        String text = buildFakeTranscript(fileName, language);
        double confidence = ThreadLocalRandom.current().nextDouble(0.75, 0.98);

        return new TranscriptionResult(text, confidence);
    }

    // ─────────────────────────────────────────────────────────────────────────

    private void simulateProcessingTime() {
        if (stubDelayMs <= 0) return;
        try {
            Thread.sleep(stubDelayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Transcription interrompue", ex);
        }
    }

    private String buildFakeTranscript(String fileName, String language) {
        return "FR".equalsIgnoreCase(language)
                ? "Transcription simulee pour le fichier : " + fileName
                : "Simulated transcript for file: " + fileName;
    }
}
