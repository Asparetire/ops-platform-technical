package com.example.ops.common.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DomainEventTest {

    @Test
    void shouldSerializeAndDeserializeKafkaPayload() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        DomainEvent source = DomainEvent.builder()
                .eventId("event-1")
                .eventType(EventTypes.ALARM_CREATED)
                .aggregateType("AlarmRecord")
                .aggregateId("100")
                .occurredAt(LocalDateTime.of(2026, 7, 29, 12, 0))
                .payload(Map.of("status", "UNHANDLED"))
                .build();

        DomainEvent restored = mapper.readValue(mapper.writeValueAsString(source), DomainEvent.class);

        assertEquals(source.getEventId(), restored.getEventId());
        assertEquals(source.getOccurredAt(), restored.getOccurredAt());
        assertEquals("UNHANDLED", restored.getPayload().get("status"));
    }
}
