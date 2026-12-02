package com.edetech.recordservice.service;

/**
 * Port de publication d'événements métier liés aux enregistrements.
 *
 * <p>Implémentation actuelle : {@link LoggingRecordingEventPublisher} (logs structurés).<br>
 * Pour une architecture event-driven réelle, remplacez par un publisher Kafka/RabbitMQ/SNS.</p>
 */
public interface RecordingEventPublisher {

    /**
     * Notifie les consommateurs qu'un enregistrement a été transcrit avec succès.
     *
     * @param event données de l'événement (immuable)
     */
    void publishRecordingTranscribed(RecordingTranscribedEvent event);
}
