package com.cache.model;

import java.time.Duration;

public class CachePolicy {
    private Duration defaultTtl;
    private Duration maxTtl;
    private int maxKeys;
    private String evictionPolicy; // LRU, LFU, FIFO
    private boolean enablePrefetch;

    // Constructors
    public CachePolicy() {
        this.defaultTtl = Duration.ofHours(1);
        this.maxTtl = Duration.ofDays(1);
        this.maxKeys = 10000;
        this.evictionPolicy = "LRU";
        this.enablePrefetch = false;
    }

    // Getters and Setters
    public Duration getDefaultTtl() { return defaultTtl; }
    public void setDefaultTtl(Duration defaultTtl) { this.defaultTtl = defaultTtl; }

    public Duration getMaxTtl() { return maxTtl; }
    public void setMaxTtl(Duration maxTtl) { this.maxTtl = maxTtl; }

    public int getMaxKeys() { return maxKeys; }
    public void setMaxKeys(int maxKeys) { this.maxKeys = maxKeys; }

    public String getEvictionPolicy() { return evictionPolicy; }
    public void setEvictionPolicy(String evictionPolicy) { this.evictionPolicy = evictionPolicy; }

    public boolean isEnablePrefetch() { return enablePrefetch; }
    public void setEnablePrefetch(boolean enablePrefetch) { this.enablePrefetch = enablePrefetch; }
}