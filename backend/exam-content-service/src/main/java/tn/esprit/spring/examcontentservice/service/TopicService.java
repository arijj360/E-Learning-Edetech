package tn.esprit.spring.examcontentservice.service;

import tn.esprit.spring.examcontentservice.dto.TopicDTO;
import tn.esprit.spring.examcontentservice.dto.TopicRequest;
import tn.esprit.spring.examcontentservice.dto.TopicResponse;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;

import java.util.List;

public interface TopicService {
    TopicResponse create(TopicRequest request);
    List<TopicResponse> findAll(CEFRLevel level, String language, ExamFormat format);
    TopicResponse findById(Long id);
    TopicResponse findRandom(CEFRLevel level, String language, ExamFormat format);
    TopicDTO drawTopic(CEFRLevel level, String language);
    TopicResponse update(Long id, TopicRequest request);
    void delete(Long id);
}
