package com.edetech.recordservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Trace d'un changement de statut. */
@Entity
@Table(name = "status_history")
public class StatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long recordingId;

    @Enumerated(EnumType.STRING)
    private RecordingStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordingStatus toStatus;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected StatusHistory() { }

    public StatusHistory(Long recordingId, RecordingStatus fromStatus, RecordingStatus toStatus, String reason) {
        this.recordingId = recordingId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.reason = reason;
        this.changedAt = LocalDateTime.now();
    }

    public RecordingStatus getFromStatus() { return fromStatus; }
    public RecordingStatus getToStatus() { return toStatus; }
    public String getReason() { return reason; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
