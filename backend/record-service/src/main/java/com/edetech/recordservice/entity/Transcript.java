package com.edetech.recordservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Résultat de la transcription Speech-to-Text pour un enregistrement donné.
 * Relation 1-1 avec {@link Recording}.
 */
@Entity
@Table(name = "transcripts")
public class Transcript {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "recording_id", nullable = false, unique = true)
    private Recording recording;

    /** Texte transcrit depuis l'audio. */
    @Column(nullable = false, columnDefinition = "text") // pas @Lob : type oid sous PostgreSQL
    private String text;

    /** Score de confiance du moteur STT (entre 0.0 et 1.0). */
    private Double confidence;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public Long getId() { return id; }

    public Recording getRecording() { return recording; }
    public void setRecording(Recording recording) { this.recording = recording; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}
