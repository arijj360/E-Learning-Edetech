package com.edetech.recordservice.controller;

import com.edetech.recordservice.service.RecordingAudioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.Locale;

/** Telechargement du fichier audio d'un enregistrement (utilise par analysis-service). */
@RestController
@RequestMapping("/api/recordings")
@Tag(name = "Recordings", description = "Reception, consultation et suppression des enregistrements audio")
public class RecordingAudioController {

    private final RecordingAudioService audioService;

    public RecordingAudioController(RecordingAudioService audioService) {
        this.audioService = audioService;
    }

    @GetMapping("/{id}/audio")
    @org.springframework.security.access.prepost.PreAuthorize(
            "@recordingAccess.canReadForAnalysis(authentication, #p0)")
    @Operation(
            summary = "Telecharger le fichier audio d'un enregistrement",
            description = "Retourne le fichier audio d'origine (audio/wav, audio/mpeg ou audio/ogg)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fichier audio"),
            @ApiResponse(responseCode = "404", description = "Enregistrement ou fichier introuvable")
    })
    public ResponseEntity<Resource> audio(@PathVariable Long id) {
        Path path = audioService.audioPath(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentTypeFor(path)))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + path.getFileName() + "\"")
                .body(new FileSystemResource(path));
    }

    private static String contentTypeFor(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".wav")) return "audio/wav";
        if (name.endsWith(".mp3")) return "audio/mpeg";
        if (name.endsWith(".ogg")) return "audio/ogg";
        return "application/octet-stream";
    }
}