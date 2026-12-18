package com.edetech.recordservice.exception;

/** Levée quand une règle métier interdit l'opération dans l'état actuel (HTTP 409). */
public class RecordingConflictException extends RuntimeException {

    private final String code;

    public RecordingConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() { return code; }
}
