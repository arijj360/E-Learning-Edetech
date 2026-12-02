package com.edetech.recordservice.controller;

import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.service.RecordingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Point d'entrée REST du service d'enregistrement audio.
 *
 * <p>Base URL : {@code /api/recordings}</p>
 */
@RestController
@RequestMapping("/api/recordings")
@Tag(name = "Recordings", description = "Reception, consultation et suppression des enregistrements audio")
public class RecordingController {

    private final RecordingService recordingService;

    public RecordingController(RecordingService recordingService) {
        this.recordingService = recordingService;
    }

    // ── POST /api/recordings ──────────────────────────────────────────────────

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Soumettre un enregistrement audio",
            description = "Recoit un fichier audio (.wav / .mp3 / .ogg, max 10 Mo), " +
                    "le sauvegarde et lance la transcription en arriere-plan."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Enregistrement cree — statut UPLOADED"),
            @ApiResponse(responseCode = "400", description = "Parametres invalides (format, taille, langue...)",
                    content = @Content(schema = @Schema(ref = "#/components/schemas/ErrorResponse"))),
            @ApiResponse(responseCode = "413", description = "Fichier trop volumineux (> 10 Mo)")
    })
    public RecordingResponse upload(
            @RequestPart("file")
            @Parameter(description = "Fichier audio (.wav, .mp3, .ogg, max 10 Mo)") MultipartFile file,

            @RequestParam
            @Parameter(description = "Identifiant de l'utilisateur proprietaire", example = "42") Long userId,

            @RequestParam
            @Parameter(description = "Langue de l'enregistrement : FR ou EN", example = "FR") String language
    ) {
        return recordingService.upload(file, userId, language);
    }

    // ── GET /api/recordings/{id} ──────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(summary = "Consulter les metadonnees d'un enregistrement")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enregistrement trouve"),
            @ApiResponse(responseCode = "404", description = "Enregistrement introuvable",
                    content = @Content(schema = @Schema(ref = "#/components/schemas/ErrorResponse")))
    })
    public RecordingResponse get(
            @PathVariable @Parameter(description = "Identifiant de l'enregistrement", example = "1") Long id
    ) {
        return recordingService.get(id);
    }

    // ── GET /api/recordings/{id}/transcript ───────────────────────────────────

    @GetMapping("/{id}/transcript")
    @Operation(
            summary = "Lire la transcription d'un enregistrement",
            description = "Retourne 409 (CONFLICT) avec le statut courant tant que la transcription n'est pas terminee."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transcription disponible"),
            @ApiResponse(responseCode = "404", description = "Enregistrement introuvable"),
            @ApiResponse(responseCode = "409", description = "Transcription pas encore prete")
    })
    public TranscriptResponse transcript(@PathVariable Long id) {
        return recordingService.transcript(id);
    }

    // ── GET /api/recordings?userId=… ──────────────────────────────────────────

    @GetMapping
    @Operation(
            summary = "Lister les enregistrements d'un utilisateur",
            description = "Resultats pagines. Parametres Pageable : page, size, sort."
    )
    @ApiResponse(responseCode = "200", description = "Liste paginee")
    public Page<RecordingResponse> list(
            @RequestParam @Parameter(description = "Identifiant de l'utilisateur", example = "42") Long userId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return recordingService.list(userId, pageable);
    }

    // ── DELETE /api/recordings/{id} ───────────────────────────────────────────

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Supprimer un enregistrement",
            description = "Suppression definitive du fichier audio et de toutes les donnees associees (RGPD)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Supprime"),
            @ApiResponse(responseCode = "404", description = "Enregistrement introuvable")
    })
    public void delete(@PathVariable Long id) {
        recordingService.delete(id);
    }
}
