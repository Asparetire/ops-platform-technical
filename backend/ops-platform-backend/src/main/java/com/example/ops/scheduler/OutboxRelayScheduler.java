package com.example.ops.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ops.module.event.entity.EventOutbox;
import com.example.ops.module.event.mapper.EventOutboxMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ops.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelayScheduler {

    private final EventOutboxMapper eventOutboxMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${ops.kafka.topic:ops.domain.events}")
    private String topic;

    @Scheduled(cron = "${ops.kafka.outbox-cron:*/5 * * * * ?}")
    public void relay() {
        LocalDateTime now = LocalDateTime.now();
        List<EventOutbox> pending = eventOutboxMapper.selectList(
                new LambdaQueryWrapper<EventOutbox>()
                        .in(EventOutbox::getStatus, "PENDING", "RETRY")
                        .and(w -> w.isNull(EventOutbox::getNextRetryAt)
                                .or().le(EventOutbox::getNextRetryAt, now))
                        .orderByAsc(EventOutbox::getId)
                        .last("LIMIT 100"));
        for (EventOutbox event : pending) {
            publish(event);
        }
    }

    private void publish(EventOutbox event) {
        try {
            kafkaTemplate.send(topic, event.getAggregateId(), event.getPayload()).get(5, TimeUnit.SECONDS);
            event.setStatus("SENT");
            event.setSentAt(LocalDateTime.now());
            event.setLastError(null);
            eventOutboxMapper.updateById(event);
        } catch (Exception e) {
            int retries = event.getRetryCount() == null ? 1 : event.getRetryCount() + 1;
            event.setRetryCount(retries);
            event.setStatus(retries >= 10 ? "DEAD" : "RETRY");
            event.setNextRetryAt(LocalDateTime.now().plusSeconds(Math.min(60, retries * 5L)));
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            event.setLastError(message.substring(0, Math.min(message.length(), 1000)));
            eventOutboxMapper.updateById(event);
            log.warn("Outbox 事件投递失败, eventId={}, retry={}", event.getEventId(), retries);
        }
    }
}
