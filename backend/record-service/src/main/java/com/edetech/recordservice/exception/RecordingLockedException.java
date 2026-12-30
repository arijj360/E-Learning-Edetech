package com.edetech.recordservice.exception;

/** Levée quand on tente de modifier ou supprimer un enregistrement verrouillé (HTTP 423). */
public class RecordingLockedException extends RuntimeException {
    public RecordingLockedException(Long id) {
        super("Enregistrement verrouille (examen) : modification et suppression interdites [id=" + id + "]");
    }
}
