package tn.esprit.edetech.simulationservice.dto;

public record TopicDto(Long id, String title, String prompt,
                       String level, String language,
                       @com.fasterxml.jackson.annotation.JsonAlias("examFormat") String format) {}
