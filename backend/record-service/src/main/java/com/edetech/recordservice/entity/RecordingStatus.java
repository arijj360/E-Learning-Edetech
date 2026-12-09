package com.edetech.recordservice.entity;

/**
 * Cycle de vie d'un enregistrement audio.
 *
 * <pre>
 *   UPLOADED ──► PROCESSING ──► TRANSCRIBED
 *                     │
 *                     └──► FAILED
 * </pre>
 */
public enum RecordingStatus {

    /** Le fichier vient d'être reçu et sauvegardé sur disque. */
    UPLOADED,

    /** La transcription asynchrone est en cours. */
    PROCESSING,

    /** La transcription est terminée et disponible. */
    TRANSCRIBED,

    /** La transcription a échoué (voir les logs pour le détail). */
    FAILED
}
