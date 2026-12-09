package tn.esprit.edetech.simulationservice.dto;

import java.time.LocalDateTime;

public record SimulationResponse(Long id, String userId, Long topicId, String topicTitle,
                                 String level, String language, String format, String status,
                                 LocalDateTime prepEndsAt, LocalDateTime startedAt,
                                 LocalDateTime endedAt) {}