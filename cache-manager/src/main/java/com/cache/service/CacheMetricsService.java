package com.cache.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class CacheMetricsService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final AtomicLong cacheHits = new AtomicLong(0);
    private final AtomicLong cacheMisses = new AtomicLong(0);
    private final AtomicLong cacheWrites = new AtomicLong(0);

    // Track cache hit/miss
    public Object getWithMetrics(String key) {
        long startTime = System.currentTimeMillis();
        Object value = redisTemplate.opsForValue().get(key);
        long endTime = System.currentTimeMillis();

        if (value != null) {
            cacheHits.incrementAndGet();
            recordLatency("cache_hit_latency", endTime - startTime);
        } else {
            cacheMisses.incrementAndGet();
        }

        return value;
    }

    // Track cache writes
    public void setWithMetrics(String key, Object value) {
        long startTime = System.currentTimeMillis();
        redisTemplate.opsForValue().set(key, value);
        long endTime = System.currentTimeMillis();

        cacheWrites.incrementAndGet();
        recordLatency("cache_write_latency", endTime - startTime);
    }

    // Record latency metrics
    private void recordLatency(String metricName, long latency) {
        String timestampKey = metricName + ":" + System.currentTimeMillis();
        redisTemplate.opsForValue().set(timestampKey, latency, 1, TimeUnit.HOURS);
    }

    // Get cache statistics
    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();

        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        long total = hits + misses;

        stats.put("cache_hits", hits);
        stats.put("cache_misses", misses);
        stats.put("total_requests", total);
        stats.put("hit_ratio", total > 0 ? (double) hits / total : 0.0);
        stats.put("miss_ratio", total > 0 ? (double) misses / total : 0.0);
        stats.put("cache_writes", cacheWrites.get());

        // Redis-specific metrics
        try {
            Long dbSize = redisTemplate.execute((RedisCallback<Long>) connection -> connection.dbSize());
            stats.put("redis_key_count", dbSize);

            Properties memoryInfo = redisTemplate.execute((RedisCallback<Properties>) connection -> connection.info("memory"));
            if (memoryInfo != null) {
                stats.put("redis_memory_usage", memoryInfo.getProperty("used_memory_human"));
            }

        } catch (Exception e) {
            stats.put("redis_metrics_error", e.getMessage());
        }

        stats.put("last_updated", LocalDateTime.now());
        return stats;
    }

    // Reset metrics
    public void resetMetrics() {
        cacheHits.set(0);
        cacheMisses.set(0);
        cacheWrites.set(0);
    }

    // Get cache size and memory usage
    public Map<String, Object> getCacheSize() {
        Map<String, Object> sizeInfo = new HashMap<>();

        try {
            Long keyCount = redisTemplate.execute((RedisCallback<Long>) connection -> connection.dbSize());
            sizeInfo.put("total_keys", keyCount);

            // You could add memory estimate logic here if needed
            if (keyCount != null && keyCount > 0) {
                sizeInfo.put("avg_key_size_estimate", "N/A - Need Redis INFO");
            }

        } catch (Exception e) {
            sizeInfo.put("error", e.getMessage());
        }

        return sizeInfo;
    }

    // Performance monitoring endpoint
    public Map<String, Object> getPerformanceMetrics() {
        Map<String, Object> metrics = new HashMap<>();

        // Combine all metrics
        metrics.putAll(getCacheStats());
        metrics.putAll(getCacheSize());

        // Add system metrics
        Runtime runtime = Runtime.getRuntime();
        metrics.put("jvm_memory_used", runtime.totalMemory() - runtime.freeMemory());
        metrics.put("jvm_memory_total", runtime.totalMemory());
        metrics.put("jvm_memory_max", runtime.maxMemory());

        return metrics;
    }
}