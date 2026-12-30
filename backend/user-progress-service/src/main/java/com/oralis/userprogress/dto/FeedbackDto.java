package com.oralis.userprogress.dto;

import java.time.LocalDateTime;

public record FeedbackDto(
        Long id,
        Long userId,
        String overallSummary,
        Double grammarScore,
        Double lexiconScore,
        Double intonationScore,
        String estimatedLevel,
        String status,
        LocalDateTime createdAt
) {
}
