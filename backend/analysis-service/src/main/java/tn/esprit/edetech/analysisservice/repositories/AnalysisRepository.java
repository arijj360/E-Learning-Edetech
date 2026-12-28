package tn.esprit.edetech.analysisservice.repositories;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.edetech.analysisservice.entities.Analysis;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface AnalysisRepository extends MongoRepository<Analysis, String> {

    /** Analyse deja faite pour cet evenement (message recu deux fois). */
    Optional<Analysis> findByRecordingIdAndTranscribedAt(Long recordingId, LocalDateTime transcribedAt);

    /** Analyse la plus recente d'un enregistrement. */
    Optional<Analysis> findFirstByRecordingIdOrderByDateDesc(Long recordingId);
}
