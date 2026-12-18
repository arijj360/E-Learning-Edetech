package com.edetech.recordservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

/** Transcription locale et hors ligne avec Vosk (un modèle par langue, chargé au premier usage). */
@Component
@ConditionalOnProperty(name = "recording.transcription.engine", havingValue = "vosk", matchIfMissing = true)
public class VoskSpeechToTextClient implements SpeechToTextClient {

    static {
        // Vosk renvoie de l'UTF-8 ; sans cela les accents sont illisibles sous Windows
        System.setProperty("jna.encoding", "UTF-8");
    }

    private static final Logger log = LoggerFactory.getLogger(VoskSpeechToTextClient.class);

    private static final Map<String, String> MODEL_NAMES = Map.of(
            "FR", "vosk-model-small-fr-0.22",
            "EN", "vosk-model-small-en-us-0.15");

    private final AudioDecoder audioDecoder;
    private final ObjectMapper objectMapper;
    private final String modelsPath;
    private final Map<String, Model> models = new HashMap<>();

    public VoskSpeechToTextClient(AudioDecoder audioDecoder, ObjectMapper objectMapper,
                                  @Value("${recording.transcription.models-path}") String modelsPath) {
        this.audioDecoder = audioDecoder;
        this.objectMapper = objectMapper;
        this.modelsPath = modelsPath;
    }

    @Override
    public TranscriptionResult transcribe(String filePath, String language) {
        try (Recognizer recognizer = new Recognizer(model(language), AudioDecoder.SAMPLE_RATE)) {
            recognizer.setWords(true);
            Result result = new Result();
            audioDecoder.decode(Path.of(filePath), (buffer, length) -> {
                if (recognizer.acceptWaveForm(buffer, length)) {
                    result.add(objectMapper.readTree(recognizer.getResult()));
                }
            });
            result.add(objectMapper.readTree(recognizer.getFinalResult()));
            if (result.words == 0) {
                throw new IllegalStateException("Aucune parole detectee dans l'audio");
            }
            return new TranscriptionResult(result.text.toString(), result.confidence / result.words);
        } catch (IOException ex) {
            throw new IllegalStateException("Transcription impossible : " + ex.getMessage(), ex);
        }
    }

    private synchronized Model model(String language) throws IOException {
        Model model = models.get(language);
        if (model == null) {
            Path path = locate(MODEL_NAMES.get(language));
            log.info("Chargement du modele Vosk {}", path);
            model = new Model(path.toString());
            models.put(language, model);
        }
        return model;
    }

    /** Cherche aussi depuis la racine du projet, répertoire de lancement par défaut d'IntelliJ. */
    private Path locate(String name) {
        for (Path base : new Path[]{Path.of(modelsPath), Path.of("backend/record-service").resolve(modelsPath)}) {
            Path candidate = base.resolve(name).toAbsolutePath().normalize();
            if (Files.isDirectory(candidate)) return candidate;
        }
        throw new IllegalStateException("Modele Vosk " + name + " absent : lancez scripts/download-models.ps1");
    }

    @PreDestroy
    synchronized void close() {
        models.values().forEach(Model::close);
        models.clear();
    }

    private static final class Result {
        private final StringJoiner text = new StringJoiner(" ");
        private double confidence;
        private int words;

        void add(JsonNode json) {
            String part = json.path("text").asText();
            if (!part.isBlank()) text.add(part);
            for (JsonNode word : json.path("result")) {
                confidence += word.path("conf").asDouble();
                words++;
            }
        }
    }
}
