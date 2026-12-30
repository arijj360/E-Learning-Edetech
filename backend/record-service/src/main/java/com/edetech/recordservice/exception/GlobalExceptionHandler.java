package com.edetech.recordservice.exception;

import com.edetech.recordservice.dto.ErrorResponse;
import com.edetech.recordservice.dto.TranscriptNotReadyResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Gestionnaire global des exceptions HTTP.
 *
 * <p>Centralise la traduction des exceptions metier en reponses HTTP coherentes,
 * evitant ainsi la duplication dans chaque controleur.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ── 403 Forbidden ─────────────────────────────────────────────────────────

    /** Refus du controle de proprietaire ; les refus par role sont traites dans SecurityConfig. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        log.debug("403 — {}", ex.getMessage());
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", "Vous n'avez pas acces a cette ressource");
    }

    // ── 404 Not Found ─────────────────────────────────────────────────────────

    @ExceptionHandler(RecordingNotFoundException.class)
    ResponseEntity<ErrorResponse> handleNotFound(RecordingNotFoundException ex) {
        log.debug("404 — {}", ex.getMessage());
        return error(HttpStatus.NOT_FOUND, "RECORDING_NOT_FOUND", ex.getMessage());
    }

    // ── 409 Conflict ──────────────────────────────────────────────────────────

    @ExceptionHandler(TranscriptNotReadyException.class)
    ResponseEntity<TranscriptNotReadyResponse> handleNotReady(TranscriptNotReadyException ex) {
        log.debug("409 — transcription non prete, statut={}", ex.getStatus());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new TranscriptNotReadyResponse("TRANSCRIPT_NOT_READY", ex.getStatus()));
    }

    @ExceptionHandler(RecordingConflictException.class)
    ResponseEntity<ErrorResponse> handleConflict(RecordingConflictException ex) {
        log.debug("409 — {}", ex.getMessage());
        return error(HttpStatus.CONFLICT, ex.getCode(), ex.getMessage());
    }

    // ── 423 Locked ────────────────────────────────────────────────────────────

    @ExceptionHandler(RecordingLockedException.class)
    ResponseEntity<ErrorResponse> handleLocked(RecordingLockedException ex) {
        log.debug("423 — {}", ex.getMessage());
        return error(HttpStatus.LOCKED, "RECORDING_LOCKED", ex.getMessage());
    }

    // ── 400 Bad Request ───────────────────────────────────────────────────────

    @ExceptionHandler({
            InvalidRecordingException.class,
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            IllegalArgumentException.class
    })
    ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        log.debug("400 — {}", ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, "INVALID_RECORDING", ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.debug("400 — {}", ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, "INVALID_BODY", "Corps JSON absent ou invalide");
    }

    // ── 413 Payload Too Large ─────────────────────────────────────────────────

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorResponse> handleTooLarge(MaxUploadSizeExceededException ex) {
        log.debug("413 — fichier trop volumineux");
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE",
                "Le fichier audio ne doit pas depasser 10 Mo");
    }

    // ── 500 Internal Server Error ─────────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("500 — erreur inattendue", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Une erreur interne est survenue");
    }

    // ─────────────────────────────────────────────────────────────────────────

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(code, message));
    }
}
