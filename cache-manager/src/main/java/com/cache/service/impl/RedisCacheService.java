package com.cache.service.impl;

import com.cache.exception.CacheException;
import com.cache.model.CacheStats;
import com.cache.service.CacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class RedisCacheService implements CacheService {

    private static final Logger logger = LoggerFactory.getLogger(RedisCacheService.class);

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // Statistics tracking (in-memory for now)
    private long hitCount = 0;
    private long missCount = 0;

    @Override
    public void put(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            logger.debug("Cache PUT: key={}", key);
        } catch (Exception e) {
            logger.error("Error putting value to cache for key: {}", key, e);
            throw new CacheException("Failed to put value in cache", e);
        }
    }

    @Override
    public void put(String key, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl.toSeconds(), TimeUnit.SECONDS);
            logger.debug("Cache PUT with TTL: key={}, ttl={}s", key, ttl.toSeconds());
        } catch (Exception e) {
            logger.error("Error putting value to cache with TTL for key: {}", key, e);
            throw new CacheException("Failed to put value in cache with TTL", e);
        }
    }

    @Override
    public Optional<Object> get(String key) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            if (value != null) {
                hitCount++;
                logger.debug("Cache HIT: key={}", key);
                return Optional.of(value);
            } else {
                missCount++;
                logger.debug("Cache MISS: key={}", key);
                return Optional.empty();
            }
        } catch (Exception e) {
            missCount++;
            logger.error("Error getting value from cache for key: {}", key, e);
            throw new CacheException("Failed to get value from cache", e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Boolean deleted = redisTemplate.delete(key);
            logger.debug("Cache DELETE: key={}, deleted={}", key, deleted);
        } catch (Exception e) {
            logger.error("Error deleting key from cache: {}", key, e);
            throw new CacheException("Failed to delete key from cache", e);
        }
    }

    @Override
    public boolean exists(String key) {
        try {
            Boolean exists = redisTemplate.hasKey(key);
            logger.debug("Cache EXISTS: key={}, exists={}", key, exists);
            return Boolean.TRUE.equals(exists);
        } catch (Exception e) {
            logger.error("Error checking if key exists in cache: {}", key, e);
            throw new CacheException("Failed to check key existence in cache", e);
        }
    }

    @Override
    public void putAll(Map<String, Object> entries) {
        try {
            redisTemplate.opsForValue().multiSet(entries);
            logger.debug("Cache PUT_ALL: {} entries", entries.size());
        } catch (Exception e) {
            logger.error("Error putting multiple values to cache", e);
            throw new CacheException("Failed to put multiple values in cache", e);
        }
    }

    @Override
    public Map<String, Object> getAll(Set<String> keys) {
        try {
            List<String> keyList = new ArrayList<>(keys);
            List<Object> values = redisTemplate.opsForValue().multiGet(keyList);

            Map<String, Object> result = new HashMap<>();
            for (int i = 0; i < keyList.size(); i++) {
                Object value = values.get(i);
                if (value != null) {
                    result.put(keyList.get(i), value);
                    hitCount++;
                } else {
                    missCount++;
                }
            }

            logger.debug("Cache GET_ALL: requested={}, found={}", keys.size(), result.size());
            return result;
        } catch (Exception e) {
            missCount += keys.size();
            logger.error("Error getting multiple values from cache", e);
            throw new CacheException("Failed to get multiple values from cache", e);
        }
    }

    @Override
    public void deleteAll(Set<String> keys) {
        try {
            Long deletedCount = redisTemplate.delete(keys);
            logger.debug("Cache DELETE_ALL: requested={}, deleted={}", keys.size(), deletedCount);
        } catch (Exception e) {
            logger.error("Error deleting multiple keys from cache", e);
            throw new CacheException("Failed to delete multiple keys from cache", e);
        }
    }

    @Override
    public void clear() {
        try {
            // Get all keys and delete them (be careful in production!)
            Set<String> keys = redisTemplate.keys("*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                logger.debug("Cache CLEAR: deleted {} keys", keys.size());
            }
        } catch (Exception e) {
            logger.error("Error clearing cache", e);
            throw new CacheException("Failed to clear cache", e);
        }
    }

    @Override
    public long size() {
        try {
            // This is an approximation - in a cluster, each node might have different keys
            Set<String> keys = redisTemplate.keys("*");
            long size = keys != null ? keys.size() : 0;
            logger.debug("Cache SIZE: {}", size);
            return size;
        } catch (Exception e) {
            logger.error("Error getting cache size", e);
            throw new CacheException("Failed to get cache size", e);
        }
    }

    @Override
    public Set<String> keys(String pattern) {
        try {
            Set<String> keys = redisTemplate.keys(pattern);
            logger.debug("Cache KEYS: pattern={}, found={}", pattern, keys != null ? keys.size() : 0);
            return keys != null ? keys : new HashSet<>();
        } catch (Exception e) {
            logger.error("Error getting keys with pattern: {}", pattern, e);
            throw new CacheException("Failed to get keys with pattern", e);
        }
    }

    @Override
    public void expire(String key, Duration ttl) {
        try {
            Boolean result = redisTemplate.expire(key, ttl.toSeconds(), TimeUnit.SECONDS);
            logger.debug("Cache EXPIRE: key={}, ttl={}s, success={}", key, ttl.toSeconds(), result);
        } catch (Exception e) {
            logger.error("Error setting expiration for key: {}", key, e);
            throw new CacheException("Failed to set expiration for key", e);
        }
    }

    @Override
    public Duration getTtl(String key) {
        try {
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            logger.debug("Cache GET_TTL: key={}, ttl={}s", key, ttl);

            if (ttl == null || ttl == -2) {
                // Key doesn't exist
                return Duration.ZERO;
            } else if (ttl == -1) {
                // Key exists but has no expiration
                return Duration.ofSeconds(-1);
            } else {
                return Duration.ofSeconds(ttl);
            }
        } catch (Exception e) {
            logger.error("Error getting TTL for key: {}", key, e);
            throw new CacheException("Failed to get TTL for key", e);
        }
    }

    @Override
    public CacheStats getStats() {
        try {
            CacheStats stats = new CacheStats(hitCount, missCount);
            stats.setTotalKeys(size());

            // Add more cluster-specific stats if needed
            logger.debug("Cache STATS: hits={}, misses={}, total={}, hitRatio={}",
                    hitCount, missCount, stats.getTotalRequests(), stats.getHitRatio());

            return stats;
        } catch (Exception e) {
            logger.error("Error getting cache statistics", e);
            throw new CacheException("Failed to get cache statistics", e);
        }
    }

    @Override
    public void warmCache(Map<String, Object> data) {
        try {
            putAll(data);
            logger.info("Cache WARM: loaded {} entries", data.size());
        } catch (Exception e) {
            logger.error("Error warming cache", e);
            throw new CacheException("Failed to warm cache", e);
        }
    }

    @Override
    public void setValue(String key, Object value) {
        put(key, value);
    }

    @Override
    public void setValue(String key, Object value, long ttl, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl, unit);
            logger.debug("Cache SET with TTL: key={}, ttl={} {}", key, ttl, unit);
        } catch (Exception e) {
            logger.error("Error setting value with TTL for key: {}", key, e);
            throw new CacheException("Failed to set value with TTL", e);
        }
    }

    @Override
    public void deleteValue(String key) {
        delete(key);
    }

    @Override
    public boolean hasKey(String key) {
        return exists(key);
    }


}