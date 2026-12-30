package tn.esprit.edetech.simulationservice.dto;

public record CreateSimulationRequest(
        String userId,
        Long topicId,
        String level,
        String language
) {
    public CreateSimulationRequest(String userId, Long topicId, String level) {
        this(userId, topicId, level, null);
    }
}