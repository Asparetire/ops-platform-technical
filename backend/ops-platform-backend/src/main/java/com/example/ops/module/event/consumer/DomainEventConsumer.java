package com.example.ops.module.event.consumer;

import com.example.ops.common.cache.DashboardCacheEvictor;
import com.example.ops.common.event.DomainEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ops.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DomainEventConsumer {

    private final ObjectMapper objectMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final DashboardCacheEvictor dashboardCacheEvictor;

    @KafkaListener(topics = "${ops.kafka.topic:ops.domain.events}")
    public void consume(String message) throws Exception {
        DomainEvent event = objectMapper.readValue(message, DomainEvent.class);
        String idempotencyKey = "ops:kafka:consumed:" + event.getEventId();
        Boolean firstConsume = stringRedisTemplate.opsForValue()
                .setIfAbsent(idempotencyKey, "1", Duration.ofDays(7));
        if (!Boolean.TRUE.equals(firstConsume)) {
            log.debug("忽略重复事件: {}", event.getEventId());
            return;
        }
        try {
            if (affectsDashboard(event.getEventType())) {
                dashboardCacheEvictor.clearAll();
            }
            log.info("消费领域事件: type={}, aggregate={}#{}",
                    event.getEventType(), event.getAggregateType(), event.getAggregateId());
        } catch (RuntimeException e) {
            stringRedisTemplate.delete(idempotencyKey);
            throw e;
        }
    }

    private boolean affectsDashboard(String eventType) {
        return eventType != null && (eventType.startsWith("alarm.")
                || eventType.startsWith("work-order.")
                || eventType.startsWith("device."));
    }
}
