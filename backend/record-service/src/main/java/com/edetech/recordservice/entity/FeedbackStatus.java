package com.edetech.recordservice.entity;

/** Décision du formateur sur le feedback d'un enregistrement (feedback-service). */
public enum FeedbackStatus {

    /** Feedback validé tel quel. */
    VALIDATED,

    /** Feedback validé après correction des scores. */
    ADJUSTED
}
