package tn.esprit.spring.examcontentservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.examcontentservice.dto.TopicDTO;
import tn.esprit.spring.examcontentservice.dto.TopicRequest;
import tn.esprit.spring.examcontentservice.dto.TopicResponse;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;
import tn.esprit.spring.examcontentservice.entity.Topic;
import tn.esprit.spring.examcontentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.examcontentservice.metrics.ExamContentMetrics;
import tn.esprit.spring.examcontentservice.producer.TopicProducer;
import tn.esprit.spring.examcontentservice.repository.TopicRepository;
import tn.esprit.spring.examcontentservice.service.TopicService;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Transactional
public class TopicServiceImpl implements TopicService {

    private final TopicRepository topicRepository;
    private final TopicProducer topicProducer;
    private final ExamContentMetrics metrics;

    @Override
    public TopicResponse create(TopicRequest request) {
        Topic topic = new Topic();
        apply(topic, request);
        Topic saved = topicRepository.save(topic);
        topicProducer.sendTopicCreated("Nouveau sujet cree : " + saved.getTitle() + " (ID: " + saved.getId() + ")");
        metrics.topicCreated();
        return TopicResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicResponse> findAll(CEFRLevel level, String language, ExamFormat format) {
        return topicRepository.search(level, blankToNull(language), format).stream()
                .map(TopicResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TopicResponse findById(Long id) {
        return TopicResponse.from(get(id));
    }

    @Override
    @Transactional(readOnly = true)
    public TopicResponse findRandom(CEFRLevel level, String language, ExamFormat format) {
        return TopicResponse.from(pickRandom(level, language, format));
    }

    @Override
    @Transactional(readOnly = true)
    public TopicDTO drawTopic(CEFRLevel level, String language) {
        return TopicDTO.from(pickRandom(level, language, null));
    }

    @Override
    public TopicResponse update(Long id, TopicRequest request) {
        Topic topic = get(id);
        apply(topic, request);
        return TopicResponse.from(topic);
    }

    @Override
    public void delete(Long id) {
        topicRepository.delete(get(id));
    }

    private Topic pickRandom(CEFRLevel level, String language, ExamFormat format) {
        List<Topic> candidates = topicRepository.search(level, blankToNull(language), format);
        if (candidates.isEmpty()) {
            metrics.topicNotFound(level, language);
            throw new ResourceNotFoundException("Aucun sujet ne correspond aux filtres demandes");
        }
        Topic drawn = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        metrics.topicDrawn(drawn.getLevel(), drawn.getLanguage());
        return drawn;
    }

    private Topic get(Long id) {
        return topicRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sujet", id));
    }

    private static void apply(Topic topic, TopicRequest r) {
        topic.setTitle(r.title().trim());
        topic.setPrompt(r.prompt().trim());
        topic.setLevel(r.level());
        topic.setLanguage(r.language().trim());
        topic.setFormat(r.format());
        topic.setPreparationTimeMin(r.preparationTimeMin());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
