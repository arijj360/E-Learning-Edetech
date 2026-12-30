package esprit.tn.certificationservice.controller;

import esprit.tn.certificationservice.entities.Attestation;
import esprit.tn.certificationservice.repositories.AttestationPdfRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/attestations")
public class AttestationPdfController {

    private final AttestationPdfRepository repository;

    @Value("${app.verify-base-url:http://localhost:8089/certification}")
    private String baseUrl;

    AttestationPdfController(AttestationPdfRepository repository) {
        this.repository = repository;
    }

    // Page blanche avec le QR code et la référence
    @Transactional(readOnly = true)
    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) throws Exception {
        Attestation a = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return reponse(AttestationDocument.qr(a.getReference(), lien(a)),
                "attachment; filename=qr-" + id + ".pdf");
    }

    // Attestation complète
    @Transactional(readOnly = true)
    @GetMapping(value = "/verify/{reference}", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> verify(@PathVariable String reference) throws Exception {
        Attestation a = repository.findFirstByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return reponse(AttestationDocument.pdf(a, lien(a)),
                "inline; filename=attestation.pdf");
    }

    private String lien(Attestation a) {
        return baseUrl + "/api/attestations/verify/" + a.getReference();
    }

    private ResponseEntity<byte[]> reponse(byte[] contenu, String disposition) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(contenu);
    }
}