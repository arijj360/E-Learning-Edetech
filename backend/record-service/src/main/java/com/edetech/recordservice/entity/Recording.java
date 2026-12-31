package com.edetech.recordservice.entity;

import jakarta.persistence.*;

import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

/**
 * Entité principale représentant un enregistrement audio soumis par un utilisateur.
 * Cycle de vie : voir {@link RecordingStatus}.
 */
@Entity
@DynamicUpdate // evite que la transcription asynchrone ecrase un PATCH simultane
@Table(name = "recordings", uniqueConstraints = {
        // Garantissent les regles meme si deux requetes arrivent en meme temps
        @UniqueConstraint(name = "uk_recording_content", columnNames = {"user_id", "content_hash"}),
        @UniqueConstraint(name = "uk_recording_attempt", columnNames = {"user_id", "session_id", "attempt_number"})
})
public class Recording {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'utilisateur propriétaire de l'enregistrement. */
    @Column(name = "user_id", nullable = false)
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

    /** Empreinte SHA-256 du fichier, utilisée pour bloquer les doublons. */
    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordingMode mode = RecordingMode.TRAINING;

    /** Session d'examen ou de simulation (obligatoire en EXAM). */
    @Column(name = "session_id")
    private Long sessionId;

    /** Numéro de tentative, renseigné seulement si le mode limite les tentatives. */
    @Column(name = "attempt_number")
    private Integer attemptNumber;

    /** Un enregistrement verrouillé ne peut être ni modifié ni supprimé. */
    @Column(nullable = false)
    private boolean locked;

    /** Raison du dernier échec de transcription. */
    @Column(length = 500)
    private String failureReason;

    /** Vrai quand le broker a confirmé la réception de RecordingTranscribed. */
    @Column(nullable = false)
    private boolean eventPublished;

    /** Décision du formateur, null tant qu'aucun feedback n'est validé. */
    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_status", length = 20)
    private FeedbackStatus feedbackStatus;

    /** Durée audio en secondes, mesurée par le serveur. */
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

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

    public RecordingMode getMode() { return mode; }
    public void setMode(RecordingMode mode) { this.mode = mode; }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }

    public Integer getAttemptNumber() { return attemptNumber; }
    public void setAttemptNumber(Integer attemptNumber) { this.attemptNumber = attemptNumber; }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public boolean isEventPublished() { return eventPublished; }
    public void setEventPublished(boolean eventPublished) { this.eventPublished = eventPublished; }

    public FeedbackStatus getFeedbackStatus() { return feedbackStatus; }
    public void setFeedbackStatus(FeedbackStatus feedbackStatus) { this.feedbackStatus = feedbackStatus; }

    public RecordingStatus getStatus() { return status; }
    public void setStatus(RecordingStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public Transcript getTranscript() { return transcript; }
    public void setTranscript(Transcript transcript) { this.transcript = transcript; }
}
