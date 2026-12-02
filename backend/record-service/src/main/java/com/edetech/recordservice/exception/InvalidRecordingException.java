package com.edetech.recordservice.exception;

/** Levée quand la validation d'un fichier audio ou de ses paramètres échoue. */
public class InvalidRecordingException extends RuntimeException {
    public InvalidRecordingException(String message) {
        super(message);
    }
}
