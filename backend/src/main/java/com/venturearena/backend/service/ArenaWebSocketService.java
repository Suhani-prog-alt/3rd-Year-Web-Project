package com.venturearena.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.venturearena.backend.config.ArenaRawWebSocketHandler;
import com.venturearena.backend.dto.ArenaEventMessage;
import com.venturearena.backend.enums.ArenaEventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ArenaWebSocketService {

    private static final Logger log = LoggerFactory.getLogger(ArenaWebSocketService.class);

    private final SimpMessagingTemplate messagingTemplate;
    private final ArenaRawWebSocketHandler rawWebSocketHandler;
    private final ObjectMapper objectMapper;

    public ArenaWebSocketService(
            SimpMessagingTemplate messagingTemplate,
            ArenaRawWebSocketHandler rawWebSocketHandler,
            ObjectMapper objectMapper) {
        this.messagingTemplate = messagingTemplate;
        this.rawWebSocketHandler = rawWebSocketHandler;
        this.objectMapper = objectMapper;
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

        try {
            rawWebSocketHandler.broadcastJson(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize WebSocket event for raw broadcast: {}", ex.getMessage());
        }
    }
}
