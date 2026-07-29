package com.example.ops.common.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedisLockService {

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate stringRedisTemplate;

    public LockToken tryLock(String key, Duration leaseTime) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = stringRedisTemplate.opsForValue().setIfAbsent(key, token, leaseTime);
            return Boolean.TRUE.equals(acquired) ? new LockToken(key, token, true) : null;
        } catch (RuntimeException e) {
            log.warn("Redis 分布式锁不可用,退化为数据库唯一约束: key={}", key);
            return new LockToken(key, token, false);
        }
    }

    public void unlock(LockToken lockToken) {
        if (lockToken == null || !lockToken.acquiredInRedis()) {
            return;
        }
        stringRedisTemplate.execute(
                UNLOCK_SCRIPT,
                Collections.singletonList(lockToken.key()),
                lockToken.token());
    }

    public record LockToken(String key, String token, boolean acquiredInRedis) {
    }
}
