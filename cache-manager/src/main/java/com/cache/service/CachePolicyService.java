package com.cache.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class CachePolicyService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // LRU (Least Recently Used) - Redis native support
    public void setWithLRU(String key, Object value, long maxMemory) {
        redisTemplate.opsForValue().set(key, value);
        // Configure Redis maxmemory policy to allkeys-lru
    }

    // TTL-based eviction
    public void setWithTTL(String key, Object value, long ttlSeconds) {
        redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
    }

    // LFU (Least Frequently Used) simulation
    public void setWithLFU(String key, Object value) {
        String accessCountKey = "access_count:" + key;
        redisTemplate.opsForValue().set(key, value);
        redisTemplate.opsForValue().set(accessCountKey, 0);
    }

    public Object getWithLFU(String key) {
        String accessCountKey = "access_count:" + key;
        Object value = redisTemplate.opsForValue().get(key);
        if (value != null) {
            redisTemplate.opsForValue().increment(accessCountKey);
        }
        return value;
    }

    // Manual eviction based on pattern
    public long evictByPattern(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            return redisTemplate.delete(keys);
        }
        return 0;
    }

    // Size-based eviction
    public void evictIfOverSize(String keyPattern, long maxSize) {
        Set<String> keys = redisTemplate.keys(keyPattern);
        if (keys != null && keys.size() > maxSize) {
            long toDelete = keys.size() - maxSize;
            keys.stream().limit(toDelete).forEach(redisTemplate::delete);
        }
    }
}