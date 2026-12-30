package com.edetech.recordservice.entity;

/**
 * Cycle de vie d'un enregistrement audio.
 *
 * <pre>
 *   UPLOADED ──► VALIDATED ──► PROCESSING ──► TRANSCRIBED ──► ANALYZED
 *                    │          │     ▲
 *                    └► FAILED ◄┘     │
 *                         └───────────┘ (relance)
 * </pre>
 *
 * Toute autre transition est refusée (voir {@link #canTransitionTo}).
 */
public enum RecordingStatus {

    /** Déposé : le fichier vient d'être reçu. */
    UPLOADED,

    /** Validé : format, taille, durée, doublon et règles du mode vérifiés. */
    VALIDATED,

    /** La transcription asynchrone est en cours. */
    PROCESSING,

    /** La transcription est terminée et disponible. */
    TRANSCRIBED,

    /** Analysé : analysis-service a terminé son traitement. */
    ANALYZED,

    /** La transcription a échoué ; elle peut être relancée. */
    FAILED;

    public boolean canTransitionTo(RecordingStatus next) {
        return switch (this) {
            case UPLOADED -> next == VALIDATED;
            case VALIDATED -> next == PROCESSING || next == FAILED;
            case PROCESSING -> next == TRANSCRIBED || next == FAILED;
            case TRANSCRIBED -> next == ANALYZED;
            case FAILED -> next == PROCESSING;
            case ANALYZED -> false;
        };
    }
}
