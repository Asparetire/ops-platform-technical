package com.example.ops.common.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DashboardCacheEvictor {

    private final CacheManager cacheManager;

    public void clearAll() {
        for (String cacheName : CacheNames.DASHBOARD_CACHES) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }
    }
}
