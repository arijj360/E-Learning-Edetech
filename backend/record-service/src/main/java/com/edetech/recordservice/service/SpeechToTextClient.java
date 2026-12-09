package com.edetech.recordservice.service;

/**
 * Port (interface hexagonale) vers un moteur Speech-to-Text.
 *
 * <p>En développement : {@link StubSpeechToTextClient} (réponse simulée).<br>
 * En production : à remplacer par une implémentation HTTP vers Whisper, Vosk,
 * Google Speech-to-Text, etc.</p>
 */
public interface SpeechToTextClient {

    /**
     * Transcrit un fichier audio en texte.
     *
     * @param filePath chemin absolu du fichier audio sur le disque
     * @param language code langue ("FR" ou "EN")
     * @return résultat contenant le texte transcrit et le score de confiance
     */
    TranscriptionResult transcribe(String filePath, String language);
}
