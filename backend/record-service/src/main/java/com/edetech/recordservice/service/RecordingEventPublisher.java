package com.edetech.recordservice.service;

/**
 * Port de publication d'événements métier liés aux enregistrements.
 *
 * <p>Par défaut : {@link RabbitRecordingEventPublisher}. Pour les tests :
 * {@link LoggingRecordingEventPublisher}.</p>
 */
public interface RecordingEventPublisher {

    /**
     * Notifie les consommateurs qu'un enregistrement a été transcrit avec succès.
     *
     * <p>Lance une exception si l'événement n'a pas pu être remis.</p>
     *
     * @param event données de l'événement (immuable)
     */
    void publishRecordingTranscribed(RecordingTranscribedEvent event);
}
