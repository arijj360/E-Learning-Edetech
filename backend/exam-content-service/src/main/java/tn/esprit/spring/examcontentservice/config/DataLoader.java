package tn.esprit.spring.examcontentservice.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.examcontentservice.entity.*;
import tn.esprit.spring.examcontentservice.repository.CriterionRepository;
import tn.esprit.spring.examcontentservice.repository.GridRepository;
import tn.esprit.spring.examcontentservice.repository.TopicRepository;

import java.util.List;

/** Donnees de demonstration pour tester dans Swagger (desactivees avec le profil "test"). */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final TopicRepository topicRepository;
    private final CriterionRepository criterionRepository;
    private final GridRepository gridRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (topicRepository.count() > 0) {
            return;
        }
        topicRepository.saveAll(List.of(
                topic("Le teletravail", "Presentez les avantages et les inconvenients du teletravail.",
                        CEFRLevel.B1, "fr", ExamFormat.MONOLOGUE, 10),
                topic("Reseaux sociaux et jeunes", "Debattez de l'influence des reseaux sociaux sur les adolescents.",
                        CEFRLevel.B2, "fr", ExamFormat.INTERACTION, 10),
                topic("Booking a hotel", "You call a hotel to book a room and negotiate the price.",
                        CEFRLevel.B1, "en", ExamFormat.ROLE_PLAY, 5),
                topic("Artificial intelligence at work", "Discuss how AI will change the job market.",
                        CEFRLevel.C1, "en", ExamFormat.MONOLOGUE, 15)));

        Criterion pronunciation = criterion("Prononciation", "Clarte et justesse des sons et de l'accentuation");
        Criterion fluency = criterion("Fluidite", "Debit, aisance et gestion des pauses");
        Criterion grammar = criterion("Grammaire", "Correction et variete des structures");
        Criterion vocabulary = criterion("Vocabulaire", "Etendue et precision du lexique");
        Criterion coherence = criterion("Coherence", "Organisation et enchainement des idees");
        criterionRepository.saveAll(List.of(pronunciation, fluency, grammar, vocabulary, coherence));

        Grid grid = new Grid();
        grid.setName("Grille B1 - Francais");
        grid.setLevel(CEFRLevel.B1);
        grid.setLanguage("fr");
        grid.getCriteria().addAll(List.of(pronunciation, fluency, grammar, vocabulary, coherence));
        grid.getDescriptors().add(descriptor(grid, fluency,
                "Peut s'exprimer avec une relative aisance malgre quelques hesitations."));
        grid.getDescriptors().add(descriptor(grid, vocabulary,
                "Dispose d'un vocabulaire suffisant pour parler de sujets familiers."));
        gridRepository.save(grid);

        log.info("Donnees de demonstration chargees : 4 sujets, 5 criteres, 1 grille");
    }

    private static Topic topic(String title, String prompt, CEFRLevel level, String lang, ExamFormat format, int prep) {
        Topic t = new Topic();
        t.setTitle(title);
        t.setPrompt(prompt);
        t.setLevel(level);
        t.setLanguage(lang);
        t.setFormat(format);
        t.setPreparationTimeMin(prep);
        return t;
    }

    private static Criterion criterion(String name, String description) {
        Criterion c = new Criterion();
        c.setName(name);
        c.setDescription(description);
        return c;
    }

    private static Descriptor descriptor(Grid grid, Criterion criterion, String text) {
        Descriptor d = new Descriptor();
        d.setGrid(grid);
        d.setCriterion(criterion);
        d.setText(text);
        return d;
    }
}
