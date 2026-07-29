package com.example.ops.scheduler;

import com.example.ops.module.alarm.service.AlarmRecordService;
import com.example.ops.common.redis.RedisLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ops.scheduler", name = "alarm-enabled", havingValue = "true", matchIfMissing = true)
public class AlarmScanScheduler {

    private final AlarmRecordService alarmRecordService;
    private final RedisLockService redisLockService;

    @Scheduled(cron = "${ops.scheduler.alarm-cron:0 */1 * * * ?}")
    public void scan() {
        RedisLockService.LockToken lock = null;
        try {
            lock = redisLockService.tryLock("ops:lock:alarm-scan", Duration.ofMinutes(2));
            if (lock == null) {
                log.debug("[定时任务] 其他实例正在执行告警扫描,本次跳过");
                return;
            }
            int created = alarmRecordService.scanAlarms();
            if (created > 0) {
                log.info("[定时任务] 告警扫描新增告警: {} 条", created);
            }
        } catch (Exception e) {
            log.error("[定时任务] 告警扫描失败", e);
        } finally {
            redisLockService.unlock(lock);
        }
    }
}
