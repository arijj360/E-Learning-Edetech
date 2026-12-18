package com.edetech.recordservice.service;

import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.RecordingUpdateRequest;
import com.edetech.recordservice.dto.StatusHistoryResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.entity.RecordingMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Cas d'usage de la gestion des enregistrements audio. */
public interface RecordingService {

    /**
     * Contrôle le fichier et les règles du mode, le stocke, puis lance la transcription.
     *
     * @param sessionId session d'examen ou de simulation, obligatoire en EXAM
     * @throws com.edetech.recordservice.exception.InvalidRecordingException  format, taille, durée ou paramètre invalide
     * @throws com.edetech.recordservice.exception.RecordingConflictException doublon ou tentatives épuisées
     */
    RecordingResponse upload(MultipartFile file, Long userId, String language, RecordingMode mode, Long sessionId);

    RecordingResponse get(Long id);

    /** @throws com.edetech.recordservice.exception.TranscriptNotReadyException si elle n'est pas terminée */
    TranscriptResponse transcript(Long id);

    /** Changements de statut, du plus ancien au plus récent. */
    List<StatusHistoryResponse> history(Long id);

    Page<RecordingResponse> list(Long userId, Pageable pageable);

    /** Modifie seulement les champs non null. Refusé si l'enregistrement est verrouillé. */
    RecordingResponse update(Long id, RecordingUpdateRequest request);

    /** Relance une transcription en échec. */
    RecordingResponse retry(Long id);

    /** Passe de TRANSCRIBED à ANALYZED ; appelé par analysis-service. */
    RecordingResponse markAnalyzed(Long id);

    /** Supprime le fichier et les données. Refusé si verrouillé ou en cours de transcription. */
    void delete(Long id);
}
