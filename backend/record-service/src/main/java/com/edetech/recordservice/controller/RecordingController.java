package com.edetech.recordservice.controller;

import com.edetech.recordservice.config.RecordingRules;
import com.edetech.recordservice.dto.ErrorResponse;
import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.RecordingUpdateRequest;
import com.edetech.recordservice.dto.StatusHistoryResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.entity.RecordingMode;
import com.edetech.recordservice.security.RecordingAccess;
import com.edetech.recordservice.service.RecordingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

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

    private final RecordingRules rules;

    private final RecordingAccess access;

    public RecordingController(RecordingService recordingService, RecordingRules rules, RecordingAccess access) {
        this.recordingService = recordingService;
        this.rules = rules;
        this.access = access;
    }

    // ── GET /api/recordings/rules ─────────────────────────────────────────────

    @GetMapping("/rules")
    @Operation(
            summary = "Voir les regles de chaque mode",
            description = "Durees, nombre de tentatives et verrouillage pour TRAINING, SIMULATION et EXAM."
    )
    public Map<RecordingMode, RecordingRules.Rule> rules() {
        return rules.rules();
    }

    // ── POST /api/recordings ──────────────────────────────────────────────────

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Soumettre un enregistrement audio",
            description = "Verifie le format reel, la taille (max 10 Mo), la duree selon le mode, les doublons " +
                    "et les tentatives, puis lance la transcription en arriere-plan. " +
                    "Le proprietaire est l'utilisateur du token (claim user_id)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Enregistrement cree — statut VALIDATED"),
            @ApiResponse(responseCode = "400", description = "Parametres invalides (format, taille, langue...)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Audio deja depose ou tentatives epuisees",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "413", description = "Fichier trop volumineux (> 10 Mo)")
    })
    public RecordingResponse upload(
            @RequestPart("file")
            @Parameter(description = "Fichier audio (.wav, .mp3, .ogg, max 10 Mo)") MultipartFile file,

            @RequestParam
            @Parameter(description = "Langue de l'enregistrement : FR ou EN", example = "FR") String language,

            @RequestParam(defaultValue = "TRAINING")
            @Parameter(description = "Mode : les regles appliquees en dependent") RecordingMode mode,

            @RequestParam(required = false)
            @Parameter(description = "Session d'examen ou de simulation (obligatoire en EXAM)") Long sessionId,

            Authentication authentication
    ) {
        return recordingService.upload(file, access.currentUserId(authentication), language, mode, sessionId);
    }

    // ── GET /api/recordings/{id} ──────────────────────────────────────────────

    @GetMapping("/{id}")
    @PreAuthorize("@recordingAccess.canReadForAnalysis(authentication, #id)")
    @Operation(summary = "Consulter les metadonnees d'un enregistrement")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enregistrement trouve"),
            @ApiResponse(responseCode = "404", description = "Enregistrement introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public RecordingResponse get(
            @PathVariable @Parameter(description = "Identifiant de l'enregistrement", example = "1") Long id
    ) {
        return recordingService.get(id);
    }

    // ── GET /api/recordings/{id}/transcript ───────────────────────────────────

    @GetMapping("/{id}/transcript")
    @PreAuthorize("@recordingAccess.canReadForAnalysis(authentication, #id)")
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

    // ── GET /api/recordings/{id}/history ──────────────────────────────────────

    @GetMapping("/{id}/history")
    @PreAuthorize("@recordingAccess.canRead(authentication, #id)")
    @Operation(
            summary = "Voir le cycle de vie d'un enregistrement",
            description = "Tous les changements de statut, du plus ancien au plus recent."
    )
    public List<StatusHistoryResponse> history(@PathVariable Long id) {
        return recordingService.history(id);
    }

    // ── POST /api/recordings/{id}/retry ───────────────────────────────────────

    @PostMapping("/{id}/retry")
    @PreAuthorize("@recordingAccess.isOwner(authentication, #id)")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Relancer une transcription en echec", description = "Possible seulement au statut FAILED.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Transcription relancee"),
            @ApiResponse(responseCode = "409", description = "Statut different de FAILED",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public RecordingResponse retry(@PathVariable Long id) {
        return recordingService.retry(id);
    }

    // ── POST /api/recordings/{id}/analyzed ────────────────────────────────────

    @PostMapping("/{id}/analyzed")
    @Operation(
            summary = "Signaler la fin de l'analyse",
            description = "Appele par analysis-service (role SERVICE). Passe le statut de TRANSCRIBED a ANALYZED."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut ANALYZED"),
            @ApiResponse(responseCode = "409", description = "Statut different de TRANSCRIBED",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public RecordingResponse analyzed(@PathVariable Long id) {
        return recordingService.markAnalyzed(id);
    }

    // ── GET /api/recordings?userId=… ──────────────────────────────────────────

    @GetMapping
    @Operation(
            summary = "Lister les enregistrements d'un utilisateur",
            description = "Un apprenant voit les siens ; un formateur indique userId. Parametres Pageable : page, size, sort."
    )
    @ApiResponse(responseCode = "200", description = "Liste paginee")
    public Page<RecordingResponse> list(
            @RequestParam(required = false)
            @Parameter(description = "Obligatoire pour un formateur, inutile pour un apprenant") Long userId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication
    ) {
        return recordingService.list(access.listedUserId(authentication, userId), pageable);
    }

    // ── PATCH /api/recordings/{id} ────────────────────────────────────────────

    @PatchMapping("/{id}")
    @PreAuthorize("@recordingAccess.isOwner(authentication, #id)")
    @Operation(
            summary = "Modifier un enregistrement",
            description = "Modification partielle : seuls les champs envoyes (fileName, language) sont mis a jour."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enregistrement modifie"),
            @ApiResponse(responseCode = "400", description = "Valeur invalide ou aucun champ fourni"),
            @ApiResponse(responseCode = "404", description = "Enregistrement introuvable"),
            @ApiResponse(responseCode = "423", description = "Enregistrement d'examen verrouille",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public RecordingResponse update(
            @PathVariable @Parameter(description = "Identifiant de l'enregistrement", example = "1") Long id,
            @RequestBody RecordingUpdateRequest request
    ) {
        return recordingService.update(id, request);
    }

    // ── DELETE /api/recordings/{id} ───────────────────────────────────────────

    @DeleteMapping("/{id}")
    @PreAuthorize("@recordingAccess.isOwner(authentication, #id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Supprimer un enregistrement",
            description = "Suppression definitive du fichier audio et de toutes les donnees associees (RGPD)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Supprime"),
            @ApiResponse(responseCode = "409", description = "Transcription en cours",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "423", description = "Enregistrement d'examen verrouille",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Enregistrement introuvable")
    })
    public void delete(@PathVariable Long id) {
        recordingService.delete(id);
    }
}
