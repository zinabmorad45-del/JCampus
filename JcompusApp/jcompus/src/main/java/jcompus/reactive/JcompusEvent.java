package jcompus.reactive;

import java.time.LocalDateTime;

public record JcompusEvent(
        String type,
        String message,
        Long cibleId,
        LocalDateTime timestamp
) {
    public JcompusEvent(String type, String message, Long cibleId) {
        this(type, message, cibleId, LocalDateTime.now());
    }
}