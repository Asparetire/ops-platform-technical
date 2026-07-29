package com.example.ops.module.event.service;

import java.util.Map;

public interface OutboxEventService {
    void append(String eventType, String aggregateType, Object aggregateId, Map<String, Object> payload);
}
