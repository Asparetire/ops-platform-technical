package com.example.ops.scheduler;

import com.example.ops.module.metric.service.DeviceMetricService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ops.scheduler", name = "metric-enabled", havingValue = "true", matchIfMissing = true)
public class MetricMockScheduler {

    private final DeviceMetricService deviceMetricService;

    @Scheduled(cron = "${ops.scheduler.metric-cron:0 */30 * * * ?}")
    public void generate() {
        try {
            int count = deviceMetricService.generateOneRound();
            log.info("[定时任务] 监控数据生成: {} 条", count);
        } catch (Exception e) {
            log.error("[定时任务] 监控数据生成失败", e);
        }
    }
}
