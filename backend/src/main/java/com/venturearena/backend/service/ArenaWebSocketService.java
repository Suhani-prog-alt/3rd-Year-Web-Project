package com.venturearena.backend.service;

import com.venturearena.backend.dto.ArenaEventMessage;
import com.venturearena.backend.enums.ArenaEventType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ArenaWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    public ArenaWebSocketService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishPitchEvent(Long pitchId, ArenaEventType eventType, String message, Object payload) {
        ArenaEventMessage event = new ArenaEventMessage(
                eventType,
                pitchId,
                LocalDateTime.now(),
                message,
                payload
        );
        messagingTemplate.convertAndSend("/topic/pitches/" + pitchId, event);
    }
}
