package com.edetech.recordservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Entité principale représentant un enregistrement audio soumis par un utilisateur.
 * Cycle de vie : UPLOADED → PROCESSING → TRANSCRIBED (ou FAILED).
 */
@Entity
@Table(name = "recordings")
public class Recording {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'utilisateur propriétaire de l'enregistrement. */
    @Column(nullable = false)
    private Long userId;

    /** Code langue ISO-639-1 : "FR" ou "EN". */
    @Column(nullable = false, length = 2)
    private String language;

    /** Nom original du fichier uploadé (conservé pour l'affichage). */
    @Column(nullable = false)
    private String fileName;

    /** Chemin absolu du fichier sur le disque du service. */
    @Column(nullable = false)
    private String filePath;

    /** Durée audio en secondes (null tant qu'elle n'est pas mesurée). */
    private Integer durationSeconds;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordingStatus status = RecordingStatus.UPLOADED;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToOne(mappedBy = "recording", cascade = CascadeType.ALL, orphanRemoval = true)
    private Transcript transcript;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public Long getId() { return id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }

    public RecordingStatus getStatus() { return status; }
    public void setStatus(RecordingStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public Transcript getTranscript() { return transcript; }
    public void setTranscript(Transcript transcript) { this.transcript = transcript; }
}
