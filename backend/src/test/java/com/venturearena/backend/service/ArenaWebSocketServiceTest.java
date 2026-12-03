package com.venturearena.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.venturearena.backend.config.ArenaRawWebSocketHandler;
import com.venturearena.backend.dto.ArenaEventMessage;
import com.venturearena.backend.enums.ArenaEventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ArenaWebSocketServiceTest {

    @Test
    @DisplayName("Publishes structured ArenaEventMessage to both STOMP /topic/pitches/{pitchId} and raw /ws clients")
    void shouldPublishStructuredEventToStompAndRawWebSocket() {
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        ArenaRawWebSocketHandler rawHandler = mock(ArenaRawWebSocketHandler.class);
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        ArenaWebSocketService service = new ArenaWebSocketService(template, rawHandler, mapper);

        Map<String, Object> payload = Map.of("offerId", 42L, "status", "PENDING");
        service.publishPitchEvent(7L, ArenaEventType.OFFER_CREATED, "New offer submitted", payload);

        ArgumentCaptor<ArenaEventMessage> captor = ArgumentCaptor.forClass(ArenaEventMessage.class);
        verify(template, times(1)).convertAndSend(eq("/topic/pitches/7"), captor.capture());
        verify(rawHandler, times(1)).broadcastJson(contains("\"OFFER_CREATED\""));

        ArenaEventMessage sent = captor.getValue();
        assertEquals(ArenaEventType.OFFER_CREATED, sent.eventType());
        assertEquals(7L, sent.pitchId());
        assertEquals("New offer submitted", sent.message());
        assertNotNull(sent.timestamp());
        assertEquals(payload, sent.payload());
    }
}
