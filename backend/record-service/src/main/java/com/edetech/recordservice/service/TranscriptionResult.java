package com.edetech.recordservice.service;

/**
 * Résultat brut retourné par le moteur Speech-to-Text.
 *
 * @param text       texte transcrit depuis le fichier audio
 * @param confidence score de confiance entre 0.0 (faible) et 1.0 (parfait)
 */
public record TranscriptionResult(String text, double confidence) {}
