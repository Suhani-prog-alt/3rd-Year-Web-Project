package com.venturearena.backend.service;

import com.venturearena.backend.dto.ArenaEventMessage;
import com.venturearena.backend.enums.ArenaEventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ArenaWebSocketServiceTest {

    @Test
    @DisplayName("Publishes structured ArenaEventMessage to /topic/pitches/{pitchId}")
    void shouldPublishStructuredEventToPitchTopic() {
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        ArenaWebSocketService service = new ArenaWebSocketService(template);

        Map<String, Object> payload = Map.of("offerId", 42L, "status", "PENDING");
        service.publishPitchEvent(7L, ArenaEventType.OFFER_CREATED, "New offer submitted", payload);

        ArgumentCaptor<ArenaEventMessage> captor = ArgumentCaptor.forClass(ArenaEventMessage.class);
        verify(template, times(1)).convertAndSend(eq("/topic/pitches/7"), captor.capture());

        ArenaEventMessage sent = captor.getValue();
        assertEquals(ArenaEventType.OFFER_CREATED, sent.eventType());
        assertEquals(7L, sent.pitchId());
        assertEquals("New offer submitted", sent.message());
        assertNotNull(sent.timestamp());
        assertEquals(payload, sent.payload());
    }
}
