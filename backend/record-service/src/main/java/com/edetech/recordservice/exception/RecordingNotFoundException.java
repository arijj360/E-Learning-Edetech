package com.edetech.recordservice.exception;

/** Levée quand un enregistrement demandé n'existe pas en base. */
public class RecordingNotFoundException extends RuntimeException {
    public RecordingNotFoundException(Long id) {
        super("Enregistrement introuvable [id=" + id + "]");
    }
}
