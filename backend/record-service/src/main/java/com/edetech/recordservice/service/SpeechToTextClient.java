package com.edetech.recordservice.service;

/**
 * Port (interface hexagonale) vers un moteur Speech-to-Text.
 *
 * <p>Par défaut : {@link VoskSpeechToTextClient}. Pour les tests :
 * {@link StubSpeechToTextClient} (réponse simulée).</p>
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
