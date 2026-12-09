package tn.esprit.edetech.simulationservice.dto;

public record TurnResponse(Long turnId, int turnOrder, Long audioId,
                           String content, String examinerQuestion) {}