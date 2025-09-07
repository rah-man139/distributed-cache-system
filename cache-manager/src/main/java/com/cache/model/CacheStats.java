package com.cache.model;

public class CacheStats {
    private long hitCount;
    private long missCount;
    private long totalRequests;
    private double hitRatio;
    private long evictionCount;
    private long totalKeys;
    private long memoryUsage;

    // Constructors
    public CacheStats() {}

    public CacheStats(long hitCount, long missCount) {
        this.hitCount = hitCount;
        this.missCount = missCount;
        this.totalRequests = hitCount + missCount;
        this.hitRatio = totalRequests > 0 ? (double) hitCount / totalRequests : 0.0;
    }

    // Getters and Setters
    public long getHitCount() { return hitCount; }
    public void setHitCount(long hitCount) { this.hitCount = hitCount; }

    public long getMissCount() { return missCount; }
    public void setMissCount(long missCount) { this.missCount = missCount; }

    public long getTotalRequests() { return totalRequests; }
    public void setTotalRequests(long totalRequests) { this.totalRequests = totalRequests; }

    public double getHitRatio() { return hitRatio; }
    public void setHitRatio(double hitRatio) { this.hitRatio = hitRatio; }

    public long getEvictionCount() { return evictionCount; }
    public void setEvictionCount(long evictionCount) { this.evictionCount = evictionCount; }

    public long getTotalKeys() { return totalKeys; }
    public void setTotalKeys(long totalKeys) { this.totalKeys = totalKeys; }

    public long getMemoryUsage() { return memoryUsage; }
    public void setMemoryUsage(long memoryUsage) { this.memoryUsage = memoryUsage; }
}