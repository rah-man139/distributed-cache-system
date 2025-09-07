package com.cache.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.cache")
public class CacheConfigurationProperties {

    private Redis redis = new Redis();
    private Policy policy = new Policy();
    private Monitoring monitoring = new Monitoring();

    // Redis configuration
    public static class Redis {
        private String host = "localhost";
        private int port = 6379;
        private String password;
        private int database = 0;
        private long timeout = 2000;
        private Pool pool = new Pool();

        public static class Pool {
            private int maxActive = 8;
            private int maxIdle = 8;
            private int minIdle = 0;
            private long maxWait = -1;

            // Getters and setters
            public int getMaxActive() { return maxActive; }
            public void setMaxActive(int maxActive) { this.maxActive = maxActive; }
            public int getMaxIdle() { return maxIdle; }
            public void setMaxIdle(int maxIdle) { this.maxIdle = maxIdle; }
            public int getMinIdle() { return minIdle; }
            public void setMinIdle(int minIdle) { this.minIdle = minIdle; }
            public long getMaxWait() { return maxWait; }
            public void setMaxWait(long maxWait) { this.maxWait = maxWait; }
        }

        // Getters and setters
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public int getDatabase() { return database; }
        public void setDatabase(int database) { this.database = database; }
        public long getTimeout() { return timeout; }
        public void setTimeout(long timeout) { this.timeout = timeout; }
        public Pool getPool() { return pool; }
        public void setPool(Pool pool) { this.pool = pool; }
    }

    // Cache policy configuration
    public static class Policy {
        private String evictionPolicy = "LRU";
        private long defaultTtl = 3600; // 1 hour in seconds
        private long maxMemory = 100 * 1024 * 1024; // 100MB
        private int maxKeys = 10000;

        // Getters and setters
        public String getEvictionPolicy() { return evictionPolicy; }
        public void setEvictionPolicy(String evictionPolicy) { this.evictionPolicy = evictionPolicy; }
        public long getDefaultTtl() { return defaultTtl; }
        public void setDefaultTtl(long defaultTtl) { this.defaultTtl = defaultTtl; }
        public long getMaxMemory() { return maxMemory; }
        public void setMaxMemory(long maxMemory) { this.maxMemory = maxMemory; }
        public int getMaxKeys() { return maxKeys; }
        public void setMaxKeys(int maxKeys) { this.maxKeys = maxKeys; }
    }

    // Monitoring configuration
    public static class Monitoring {
        private boolean enabled = true;
        private long metricsRetentionPeriod = 86400; // 24 hours in seconds
        private boolean enableDetailedMetrics = false;

        // Getters and setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public long getMetricsRetentionPeriod() { return metricsRetentionPeriod; }
        public void setMetricsRetentionPeriod(long metricsRetentionPeriod) { this.metricsRetentionPeriod = metricsRetentionPeriod; }
        public boolean isEnableDetailedMetrics() { return enableDetailedMetrics; }
        public void setEnableDetailedMetrics(boolean enableDetailedMetrics) { this.enableDetailedMetrics = enableDetailedMetrics; }
    }

    // Main getters and setters
    public Redis getRedis() { return redis; }
    public void setRedis(Redis redis) { this.redis = redis; }
    public Policy getPolicy() { return policy; }
    public void setPolicy(Policy policy) { this.policy = policy; }
    public Monitoring getMonitoring() { return monitoring; }
    public void setMonitoring(Monitoring monitoring) { this.monitoring = monitoring; }
}