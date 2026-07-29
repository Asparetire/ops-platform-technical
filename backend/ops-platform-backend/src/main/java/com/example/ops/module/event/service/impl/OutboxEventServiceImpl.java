package com.example.ops.module.event.service.impl;

import com.example.ops.common.event.DomainEvent;
import com.example.ops.module.event.entity.EventOutbox;
import com.example.ops.module.event.mapper.EventOutboxMapper;
import com.example.ops.module.event.service.OutboxEventService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxEventServiceImpl implements OutboxEventService {

    private final EventOutboxMapper eventOutboxMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void append(String eventType, String aggregateType, Object aggregateId, Map<String, Object> payload) {
        String eventId = UUID.randomUUID().toString();
        DomainEvent event = DomainEvent.builder()
                .eventId(eventId)
                .eventType(eventType)
                .aggregateType(aggregateType)
                .aggregateId(String.valueOf(aggregateId))
                .occurredAt(LocalDateTime.now())
                .payload(payload)
                .build();
        EventOutbox outbox = new EventOutbox();
        outbox.setEventId(eventId);
        outbox.setEventType(eventType);
        outbox.setAggregateType(aggregateType);
        outbox.setAggregateId(String.valueOf(aggregateId));
        outbox.setPayload(toJson(event));
        outbox.setStatus("PENDING");
        outbox.setRetryCount(0);
        eventOutboxMapper.insert(outbox);
    }

    private String toJson(DomainEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("领域事件序列化失败", e);
        }
    }
}
