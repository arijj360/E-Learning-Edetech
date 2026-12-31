package tn.esprit.spring.examcontentservice.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import tn.esprit.spring.examcontentservice.config.RabbitMQConfig;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.repository.TopicRepository;

import java.util.List;
import java.util.Locale;

/**
 * Metriques metier exposees sur /actuator/prometheus (prefixe examcontent_).
 * Les tags n'ont que des valeurs connues d'avance : jamais d'id ni de texte libre.
 */
@Component
public class ExamContentMetrics {

    /** Langues presentes dans DataLoader ; a completer si une nouvelle langue est ajoutee. */
    private static final List<String> LANGUAGES = List.of("fr", "en");
    private static final String OTHER = "other";

    private final MeterRegistry registry;

    public ExamContentMetrics(MeterRegistry registry, TopicRepository topicRepository) {
        this.registry = registry;
        Gauge.builder("examcontent.topics.count", topicRepository, TopicRepository::count)
                .description("Nombre de sujets en base")
                .register(registry);

        // Compteurs crees a 0 des le demarrage : Prometheus voit ainsi la toute premiere augmentation
        topicsCreated();
        messages("sent");
        messages("received");
        for (CEFRLevel level : CEFRLevel.values()) {
            gridsRequested(level);
            for (String language : List.of("fr", "en", OTHER)) {
                topicsDrawn(level, language);
                topicsNotFound(level, language);
            }
        }
    }

    public void topicDrawn(CEFRLevel level, String language) {
        topicsDrawn(level, language).increment();
    }

    public void topicNotFound(CEFRLevel level, String language) {
        topicsNotFound(level, language).increment();
    }

    public void gridRequested(CEFRLevel level) {
        gridsRequested(level).increment();
    }

    public void topicCreated() {
        topicsCreated().increment();
    }

    public void messageSent() {
        messages("sent").increment();
    }

    public void messageReceived() {
        messages("received").increment();
    }

    private Counter topicsDrawn(CEFRLevel level, String language) {
        return Counter.builder("examcontent.topics.drawn")
                .description("Sujets tires au sort")
                .tag("level", levelTag(level)).tag("language", languageTag(language))
                .register(registry);
    }

    private Counter topicsNotFound(CEFRLevel level, String language) {
        return Counter.builder("examcontent.topics.not.found")
                .description("Tirages sans aucun sujet correspondant (404)")
                .tag("level", levelTag(level)).tag("language", languageTag(language))
                .register(registry);
    }

    private Counter gridsRequested(CEFRLevel level) {
        return Counter.builder("examcontent.grids.requested")
                .description("Grilles demandees par niveau")
                .tag("level", levelTag(level))
                .register(registry);
    }

    private Counter topicsCreated() {
        // "created" est un suffixe reserve par le client Prometheus : il serait retire du nom
        return Counter.builder("examcontent.topics.creations")
                .description("Sujets crees")
                .register(registry);
    }

    private Counter messages(String direction) {
        return Counter.builder("examcontent.rabbitmq.messages")
                .description("Messages RabbitMQ envoyes et recus")
                .tag("direction", direction).tag("queue", RabbitMQConfig.QUEUE_NAME)
                .register(registry);
    }

    private static String levelTag(CEFRLevel level) {
        return level == null ? "none" : level.name();
    }

    /** EN, en et En donnent "en" ; toute langue inconnue ou absente donne "other". */
    private static String languageTag(String language) {
        String value = language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
        return LANGUAGES.contains(value) ? value : OTHER;
    }
}
