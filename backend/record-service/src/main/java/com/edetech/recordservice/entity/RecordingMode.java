package com.edetech.recordservice.entity;

/** Contexte de l'enregistrement. Les règles de chaque mode sont dans application.yml. */
public enum RecordingMode {
    /** Entraînement libre. */
    TRAINING,
    /** Simulation d'examen. */
    SIMULATION,
    /** Examen : durée imposée, tentatives limitées, enregistrement verrouillé. */
    EXAM
}
