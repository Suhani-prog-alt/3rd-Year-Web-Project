package com.venturearena.backend.dto;

import com.venturearena.backend.enums.ArenaEventType;
import java.time.LocalDateTime;

public record ArenaEventMessage(
        ArenaEventType eventType,
        Long pitchId,
        LocalDateTime timestamp,
        String message,
        Object payload
) {
}
