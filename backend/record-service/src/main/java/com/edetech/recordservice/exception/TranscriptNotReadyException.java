package com.edetech.recordservice.exception;

import com.edetech.recordservice.entity.RecordingStatus;

/**
 * Levée quand la transcription est demandée mais que le statut de l'enregistrement
 * est encore {@code UPLOADED}, {@code PROCESSING} ou {@code FAILED}.
 */
public class TranscriptNotReadyException extends RuntimeException {

    private final RecordingStatus status;

    public TranscriptNotReadyException(RecordingStatus status) {
        super("Transcription non disponible — statut courant : " + status);
        this.status = status;
    }

    public RecordingStatus getStatus() {
        return status;
    }
}
