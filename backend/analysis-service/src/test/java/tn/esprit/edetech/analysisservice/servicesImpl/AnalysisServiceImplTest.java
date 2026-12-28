package tn.esprit.edetech.analysisservice.servicesImpl;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.edetech.analysisservice.clients.RecordServiceClient;
import tn.esprit.edetech.analysisservice.entities.Analysis;
import tn.esprit.edetech.analysisservice.entities.CriterionScore;
import tn.esprit.edetech.analysisservice.messaging.RecordingTranscribedEvent;
import tn.esprit.edetech.analysisservice.repositories.AnalysisRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisServiceImplTest {

    /** Avec des microsecondes, comme les envoie record-service. */
    private static final LocalDateTime TRANSCRIBED_AT = LocalDateTime.of(2026, 12, 24, 20, 22, 36, 976384000);
    private static final LocalDateTime TRANSCRIBED_AT_MS = LocalDateTime.of(2026, 12, 24, 20, 22, 36, 976000000);

    @Mock AnalysisRepository repository;
    @Mock RecordServiceClient recordServiceClient;
    @InjectMocks AnalysisServiceImpl service;

    private static RecordingTranscribedEvent event(String text, int seconds) {
        return new RecordingTranscribedEvent(7L, 42L, 3L, null, "TRAINING", "FR",
                seconds, text, 0.9, TRANSCRIBED_AT);
    }

    @Test
    void createsAnalysisThenNotifiesRecordService() {
        when(repository.findByRecordingIdAndTranscribedAt(7L, TRANSCRIBED_AT_MS)).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Analysis analysis = service.analyzeTranscription(event("Bonjour je suis content", 2));

        assertThat(analysis.getRecordingId()).isEqualTo(7L);
        assertThat(analysis.getUserId()).isEqualTo(42L);
        assertThat(analysis.getTranscriptId()).isEqualTo(3L);
        assertThat(analysis.getTranscribedAt()).isEqualTo(TRANSCRIBED_AT_MS);
        assertThat(analysis.getMots()).extracting("mot")
                .containsExactly("bonjour", "je", "suis", "content");
        assertThat(analysis.getCriterionScores())
                .extracting(CriterionScore::getCritere, CriterionScore::getScore)
                .contains(
                        Tuple.tuple("CONFIANCE_TRANSCRIPTION", 90.0),
                        Tuple.tuple("DEBIT_MOTS_PAR_MINUTE", 120.0));

        var order = inOrder(repository, recordServiceClient);
        order.verify(repository).save(any());
        order.verify(recordServiceClient).markAnalyzed(7L);
    }

    @Test
    void duplicateMessageDoesNotCreateSecondAnalysisButStillNotifies() {
        Analysis existing = new Analysis();
        existing.setRecordingId(7L);
        when(repository.findByRecordingIdAndTranscribedAt(7L, TRANSCRIBED_AT_MS)).thenReturn(Optional.of(existing));

        Analysis analysis = service.analyzeTranscription(event("bonjour", 1));

        assertThat(analysis).isSameAs(existing);
        verify(repository, never()).save(any());
        verify(recordServiceClient).markAnalyzed(7L);
    }

    @Test
    void sameRecordingIdWithAnotherTranscriptionIsANewAnalysis() {
        // record-service redemarre : sa base H2 repart a 1, donc un ancien id revient
        LocalDateTime later = TRANSCRIBED_AT.plusDays(1);
        when(repository.findByRecordingIdAndTranscribedAt(7L, later.withNano(976000000)))
                .thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RecordingTranscribedEvent next = new RecordingTranscribedEvent(7L, 9001L, 1L, null, "SIMULATION", "EN",
                7, "hello", 0.97, later);
        Analysis analysis = service.analyzeTranscription(next);

        assertThat(analysis.getUserId()).isEqualTo(9001L);
        verify(repository).save(any());
    }

    @Test
    void recordServiceFailureIsPropagatedSoTheMessageIsRetried() {
        when(repository.findByRecordingIdAndTranscribedAt(any(), any())).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new IllegalStateException("record-service down"))
                .when(recordServiceClient).markAnalyzed(7L);

        assertThatThrownBy(() -> service.analyzeTranscription(event("bonjour", 1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void emptyTextGivesNoWords() {
        Analysis analysis = service.buildAnalysis(event("  ", 5));
        assertThat(analysis.getMots()).isEmpty();
    }

    @Test
    void fluencyIsMaxAtTargetRateAndDropsAway() {
        assertThat(AnalysisServiceImpl.fluencyScore(130)).isEqualTo(100.0);
        assertThat(AnalysisServiceImpl.fluencyScore(65)).isEqualTo(50.0);
        assertThat(AnalysisServiceImpl.fluencyScore(400)).isZero();
    }
}
