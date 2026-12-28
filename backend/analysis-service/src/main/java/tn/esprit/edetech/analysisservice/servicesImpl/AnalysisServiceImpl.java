package tn.esprit.edetech.analysisservice.servicesImpl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.edetech.analysisservice.clients.RecordServiceClient;
import tn.esprit.edetech.analysisservice.entities.Analysis;
import tn.esprit.edetech.analysisservice.entities.CriterionScore;
import tn.esprit.edetech.analysisservice.entities.WordResult;
import tn.esprit.edetech.analysisservice.messaging.RecordingTranscribedEvent;
import tn.esprit.edetech.analysisservice.repositories.AnalysisRepository;
import tn.esprit.edetech.analysisservice.services.AnalysisService;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalysisServiceImpl implements AnalysisService {

    /** Debit de reference (mots par minute) pour une parole fluide. */
    static final double TARGET_WORDS_PER_MINUTE = 130.0;

    private final AnalysisRepository analysisRepository;
    private final RecordServiceClient recordServiceClient;

    @Override
    public String hello() {
        return "hello service analysis";
    }

    @Override
    public Analysis analyzeTranscription(RecordingTranscribedEvent event) {
        // Le message peut arriver deux fois (meme recordingId et meme fin de transcription) :
        // on reutilise l'analyse existante, mais on renotifie record-service au cas ou
        // le premier appel a echoue. recordingId seul ne suffit pas : la base H2 de
        // record-service repart a 1 a chaque redemarrage.
        Analysis analysis = analysisRepository
                .findByRecordingIdAndTranscribedAt(event.recordingId(), transcribedAt(event))
                .orElseGet(() -> {
                    Analysis created = analysisRepository.save(buildAnalysis(event));
                    log.info("Analyse creee [id={}, recordingId={}]", created.getId(), event.recordingId());
                    return created;
                });

        recordServiceClient.markAnalyzed(event.recordingId());
        return analysis;
    }

    @Override
    public Optional<Analysis> findByRecordingId(Long recordingId) {
        return analysisRepository.findFirstByRecordingIdOrderByDateDesc(recordingId);
    }

    /**
     * Premiere analyse, calculee a partir du texte : confiance de la transcription
     * et debit de parole. Les mots sont listes sans score de prononciation
     * (il faudra l'audio pour les mots, phonemes, pauses et intonation).
     */
    Analysis buildAnalysis(RecordingTranscribedEvent event) {
        List<String> words = words(event.text());

        List<CriterionScore> scores = new ArrayList<>();
        if (event.confidence() != null) {
            scores.add(new CriterionScore("CONFIANCE_TRANSCRIPTION", round(event.confidence() * 100)));
        }
        if (event.durationSeconds() != null && event.durationSeconds() > 0) {
            double wordsPerMinute = words.size() * 60.0 / event.durationSeconds();
            scores.add(new CriterionScore("DEBIT_MOTS_PAR_MINUTE", round(wordsPerMinute)));
            scores.add(new CriterionScore("FLUIDITE", round(fluencyScore(wordsPerMinute))));
        }

        List<WordResult> wordResults = words.stream()
                .map(w -> {
                    WordResult r = new WordResult();
                    r.setMot(w);
                    return r;
                })
                .toList();

        Analysis analysis = new Analysis();
        analysis.setRecordingId(event.recordingId());
        analysis.setUserId(event.userId());
        analysis.setTranscriptId(event.transcriptId());
        analysis.setTranscribedAt(transcribedAt(event));
        analysis.setDate(LocalDateTime.now());
        analysis.setCriterionScores(scores);
        analysis.setMots(new ArrayList<>(wordResults));
        return analysis;
    }

    /** 100 au debit de reference, puis baisse lineaire jusqu'a 0 quand on s'en ecarte de 100 %. */
    static double fluencyScore(double wordsPerMinute) {
        double gap = Math.abs(wordsPerMinute - TARGET_WORDS_PER_MINUTE) / TARGET_WORDS_PER_MINUTE;
        return Math.max(0, 100 * (1 - gap));
    }

    private static List<String> words(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.trim().toLowerCase().split("\\s+")).toList();
    }

    /**
     * Fin de la transcription, a la milliseconde : MongoDB ne garde pas les microsecondes,
     * sans cela un doublon ne serait jamais reconnu.
     */
    static LocalDateTime transcribedAt(RecordingTranscribedEvent event) {
        return event.timestamp() == null ? null : event.timestamp().truncatedTo(ChronoUnit.MILLIS);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
