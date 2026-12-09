package com.edetech.recordservice.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests unitaires du {@link StubSpeechToTextClient}.
 */
@DisplayName("StubSpeechToTextClient")
class StubSpeechToTextClientTest {

    @Test
    @DisplayName("✅ Retourne un TranscriptionResult non null avec confiance entre 0.75 et 0.98")
    void transcribe_returnsValidResult() {
        StubSpeechToTextClient client = new StubSpeechToTextClient(0); // délai 0 pour les tests

        TranscriptionResult result = client.transcribe("/tmp/audio.wav", "FR");

        assertThat(result).isNotNull();
        assertThat(result.text()).contains("audio.wav");
        assertThat(result.confidence()).isBetween(0.75, 0.98);
    }

    @Test
    @DisplayName("✅ Transcription EN contient le nom du fichier en anglais")
    void transcribe_englishLanguage_returnsFakeEnglishText() {
        StubSpeechToTextClient client = new StubSpeechToTextClient(0);

        TranscriptionResult result = client.transcribe("/data/exam.ogg", "EN");

        assertThat(result.text()).startsWith("Simulated transcript");
        assertThat(result.text()).contains("exam.ogg");
    }

    @Test
    @DisplayName("✅ Transcription FR contient le nom du fichier en français")
    void transcribe_frenchLanguage_returnsFakeFrenchText() {
        StubSpeechToTextClient client = new StubSpeechToTextClient(0);

        TranscriptionResult result = client.transcribe("/data/cours.mp3", "FR");

        assertThat(result.text()).startsWith("Transcription simulee");
        assertThat(result.text()).contains("cours.mp3");
    }
}
