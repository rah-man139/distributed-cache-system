package com.cache.service;

import com.cache.model.CacheStats;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public interface CacheService {

    // Basic cache operations
    void put(String key, Object value);
    void put(String key, Object value, Duration ttl);
    Optional<Object> get(String key);
    void delete(String key);
    boolean exists(String key);

    // Bulk operations
    void putAll(java.util.Map<String, Object> entries);
    java.util.Map<String, Object> getAll(Set<String> keys);
    void deleteAll(Set<String> keys);

    // Cache management
    void clear();
    long size();
    Set<String> keys(String pattern);

    // TTL operations
    void expire(String key, Duration ttl);
    Duration getTtl(String key);

    // Statistics
    CacheStats getStats();

    // Cache warming
    void warmCache(java.util.Map<String, Object> data);

    void setValue(String key, Object value);
    void setValue(String key, Object value, long ttl, TimeUnit unit);
    void deleteValue(String key);
    boolean hasKey(String key);

}