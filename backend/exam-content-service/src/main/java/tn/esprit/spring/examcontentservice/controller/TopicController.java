package tn.esprit.spring.examcontentservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.examcontentservice.dto.TopicDTO;
import tn.esprit.spring.examcontentservice.dto.TopicRequest;
import tn.esprit.spring.examcontentservice.dto.TopicResponse;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;
import tn.esprit.spring.examcontentservice.service.TopicService;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
@RequiredArgsConstructor
@Tag(name = "Sujets", description = "Gestion des sujets d'examen oral")
public class TopicController {

    private final TopicService topicService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un sujet")
    public TopicResponse create(@Valid @RequestBody TopicRequest request) {
        return topicService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les sujets (filtres facultatifs : niveau, langue, format)")
    public List<TopicResponse> findAll(@RequestParam(required = false) CEFRLevel level,
                                       @RequestParam(required = false) String language,
                                       @RequestParam(required = false) ExamFormat format) {
        return topicService.findAll(level, language, format);
    }

    @GetMapping("/random")
    @Operation(summary = "Tirer un sujet au hasard")
    public TopicResponse random(@RequestParam(required = false) CEFRLevel level,
                                @RequestParam(required = false) String language,
                                @RequestParam(required = false) ExamFormat format) {
        return topicService.findRandom(level, language, format);
    }

    /** Meme chemin que random() : la presence du parametre "lang" selectionne cette variante. */
    @GetMapping(value = "/random", params = "lang")
    @Operation(summary = "Tirer un sujet au hasard en DTO (appele par simulation-service via Feign)")
    public TopicDTO draw(@RequestParam CEFRLevel level, @RequestParam(required = false) String lang) {
        return topicService.drawTopic(level, lang);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un sujet")
    public TopicResponse findById(@PathVariable Long id) {
        return topicService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un sujet")
    public TopicResponse update(@PathVariable Long id, @Valid @RequestBody TopicRequest request) {
        return topicService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un sujet")
    public void delete(@PathVariable Long id) {
        topicService.delete(id);
    }
}
