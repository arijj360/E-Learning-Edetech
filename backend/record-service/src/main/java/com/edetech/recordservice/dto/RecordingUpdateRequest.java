package com.edetech.recordservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corps de la requête PATCH : seuls les champs fournis (non null) sont modifiés.
 *
 * @param fileName nouveau nom affiché (.wav, .mp3 ou .ogg)
 * @param language nouvelle langue : FR ou EN
 */
@Schema(description = "Champs modifiables d'un enregistrement (tous optionnels)")
public record RecordingUpdateRequest(

        @Schema(description = "Nouveau nom du fichier", example = "oral_final.wav")
        String fileName,

        @Schema(description = "Nouvelle langue : FR ou EN", example = "EN")
        String language

) {}
