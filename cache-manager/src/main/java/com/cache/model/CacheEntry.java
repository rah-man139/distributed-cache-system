package com.cache.model;

import java.time.LocalDateTime;

public class CacheEntry {
    private String key;
    private Object value;
    private LocalDateTime createdAt;
    private LocalDateTime lastAccessed;
    private Long ttl; // in seconds

    // Constructors
    public CacheEntry() {}

    public CacheEntry(String key, Object value) {
        this.key = key;
        this.value = value;
        this.createdAt = LocalDateTime.now();
        this.lastAccessed = LocalDateTime.now();
    }

    // Getters and Setters
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public Object getValue() { return value; }
    public void setValue(Object value) { this.value = value; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getLastAccessed() { return lastAccessed; }
    public void setLastAccessed(LocalDateTime lastAccessed) { this.lastAccessed = lastAccessed; }

    public Long getTtl() { return ttl; }
    public void setTtl(Long ttl) { this.ttl = ttl; }
}