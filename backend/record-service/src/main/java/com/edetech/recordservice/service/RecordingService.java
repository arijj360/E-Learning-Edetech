package com.edetech.recordservice.service;

import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

/**
 * Contrat du service de gestion des enregistrements audio.
 *
 * <p>Chaque méthode correspond à un cas d'usage métier distinct :</p>
 * <ul>
 *   <li>{@link #upload} — réception du fichier + lancement asynchrone de la transcription</li>
 *   <li>{@link #get} — lecture des métadonnées</li>
 *   <li>{@link #transcript} — lecture de la transcription (409 si pas encore prête)</li>
 *   <li>{@link #list} — liste paginée pour un utilisateur</li>
 *   <li>{@link #delete} — suppression RGPD (fichier + métadonnées)</li>
 * </ul>
 */
public interface RecordingService {

    /**
     * Reçoit un fichier audio, le persiste sur disque et en base, puis déclenche
     * la transcription en arrière-plan.
     *
     * @param file     fichier audio multipart (.wav / .mp3 / .ogg, max 10 Mo)
     * @param userId   identifiant de l'utilisateur propriétaire
     * @param language code langue ("FR" ou "EN")
     * @return métadonnées de l'enregistrement créé (statut = UPLOADED)
     */
    RecordingResponse upload(MultipartFile file, Long userId, String language);

    /**
     * Retourne les métadonnées d'un enregistrement.
     *
     * @throws com.edetech.recordservice.exception.RecordingNotFoundException si l'id est inconnu
     */
    RecordingResponse get(Long id);

    /**
     * Retourne la transcription d'un enregistrement.
     *
     * @throws com.edetech.recordservice.exception.TranscriptNotReadyException si la transcription
     *         n'est pas encore terminée (statut ≠ TRANSCRIBED)
     * @throws com.edetech.recordservice.exception.RecordingNotFoundException  si l'id est inconnu
     */
    TranscriptResponse transcript(Long id);

    /**
     * Liste paginée de tous les enregistrements d'un utilisateur donné.
     */
    Page<RecordingResponse> list(Long userId, Pageable pageable);

    /**
     * Supprime définitivement un enregistrement : fichier sur disque + données en base.
     *
     * @throws com.edetech.recordservice.exception.RecordingNotFoundException si l'id est inconnu
     */
    void delete(Long id);
}
