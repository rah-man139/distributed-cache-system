package com.cache.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Service class for demonstrating various cache consistency patterns using Redis.
 * This class includes methods for write-through, write-behind, and cache-aside with versioning,
 * as well as utilities for distributed locking and cache invalidation.
 */
@Service
public class CacheConsistencyService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * Implements the write-through cache pattern.
     * This pattern ensures that data is written to both the database and the cache in a single,
     * synchronous transaction. The database write occurs first. If it fails, the cache write is
     * rolled back to maintain consistency.
     *
     * <p><b>Example Use Case:</b> This is ideal for scenarios where data consistency is a top priority,
     * such as updating a user's critical profile information (e.g., email address, account status)
     * where both the database and the cache must always be in sync to avoid data integrity issues.</p>
     *
     * @param key        The cache and database key.
     * @param value      The value to be written.
     * @param dataSource The data source (e.g., a repository or DAO) for database operations.
     * @throws RuntimeException if the database write fails, indicating a failure in the write-through operation.
     */
    public void writeThrough(String key, Object value, DataSource dataSource) {
        try {
            // 1. Write to the database first. This is the primary source of truth.
            dataSource.save(key, value);

            // 2. If the database write is successful, write to the cache.
            redisTemplate.opsForValue().set(key, value);
        } catch (Exception e) {
            // If the database write fails, roll back the cache by deleting the key
            // to prevent inconsistent state where the cache has data the DB does not.
            redisTemplate.delete(key);
            throw new RuntimeException("Write-through failed: Database write operation failed.", e);
        }
    }

    /**
     * Implements the write-behind (or write-back) cache pattern.
     * In this pattern, data is written to the cache immediately, and the database write
     * is performed asynchronously at a later time. This improves write performance
     * by decoupling the application from the database write latency.
     *
     * <p><b>Example Use Case:</b> This is suitable for applications that generate a high volume of data
     * where immediate persistence is not required. Examples include logging, session updates,
     * or tracking user events where it's more important to quickly capture the data than
     * to ensure immediate durability in the database.</p>
     *
     * @param key   The cache key.
     * @param value The value to be written.
     */
    public void writeBehind(String key, Object value) {
        // Write to the cache immediately. This is a fast operation.
        redisTemplate.opsForValue().set(key, value);

        // Mark for asynchronous database write by pushing the key to a Redis queue.
        redisTemplate.opsForList().leftPush("write_behind_queue", key + ":" + value);
    }

    /**
     * Implements the cache-aside pattern with version control to handle stale data.
     * In this approach, the application first checks the cache. On a cache miss,
     * it fetches the data from the database, populates the cache, and returns the data.
     * Versioning is used to ensure a specific version of data is retrieved,
     * which is useful in systems with multiple versions of the same entity.
     *
     * <p><b>Example Use Case:</b> This pattern is commonly used for a product catalog or a
     * document management system. When a document is updated, a new version is created.
     * The application can use a versioned key (e.g., `document:123:v2`) to
     * ensure it retrieves the correct version and avoids serving stale data from the cache.</p>
     *
     * @param key     The base key for the data.
     * @param version The version number of the data to retrieve.
     * @return The retrieved value from either the cache or the database.
     */
    public Object readWithVersioning(String key, String version) {
        // Construct a versioned key to ensure different versions of the same data
        // are stored and retrieved independently in the cache.
        String versionedKey = key + ":v" + version;
        Object cachedValue = redisTemplate.opsForValue().get(versionedKey);

        if (cachedValue == null) {
            // Cache miss: The data is not in the cache.
            // In a real application, you would fetch the data from the database here.
            // For this example, we simulate a database fetch.
            String simulatedDbValue = "DB_VALUE_" + key + "_v" + version + "_" + System.currentTimeMillis();

            // Populate the cache with the fetched data and an expiration time.
            redisTemplate.opsForValue().set(versionedKey, simulatedDbValue, 1, TimeUnit.HOURS);
            return simulatedDbValue;
        }

        // Cache hit: The data is in the cache.
        return cachedValue;
    }

    /**
     * Processes the write-behind queue. This method would typically be executed by
     * a scheduled job or a dedicated asynchronous worker. It dequeues items from Redis
     * and persists them to the database.
     */
    public void processWriteBehindQueue(DataSource dataSource) {
        // Pop an item from the write-behind queue.
        // It's a loop that continues as long as there are items in the queue.
        String queueItem = (String) redisTemplate.opsForList().rightPop("write_behind_queue");
        while (queueItem != null) {
            try {
                // Parse the queued item, which is expected to be in "key:value" format.
                String[] parts = queueItem.split(":", 2);
                if (parts.length == 2) {
                    String key = parts[0];
                    String value = parts[1];

                    // Simulate the database write. In a production environment,
                    // this would be an actual call to a data source.
                    System.out.println("Writing to database asynchronously: " + key + " = " + value);
                    dataSource.save(key, value);
                }
            } catch (Exception e) {
                System.err.println("Error processing write-behind item: " + queueItem + ". Exception: " + e.getMessage());
                // In a production system, you might implement a retry mechanism or move the
                // failed item to a dead-letter queue.
            }

            // Get the next item from the queue.
            queueItem = (String) redisTemplate.opsForList().rightPop("write_behind_queue");
        }
    }

    /**
     * Gets the current size of the write-behind queue.
     *
     * @return The number of items waiting to be processed in the write-behind queue.
     */
    public long getWriteBehindQueueSize() {
        Long size = redisTemplate.opsForList().size("write_behind_queue");
        return size != null ? size : 0;
    }

    public boolean acquireLockSimple(String lockKey, String lockValue, long expireTimeMs) {
        try {
            // Use SET NX PX in a single atomic operation
            Boolean result = redisTemplate.opsForValue().setIfAbsent(
                    lockKey,
                    lockValue,
                    java.time.Duration.ofMillis(expireTimeMs)
            );
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            System.err.println("Error acquiring lock: " + e.getMessage());
            return false;
        }
    }

    /**
     * Acquires a distributed lock using Redis.
     * This method uses a Lua script for an atomic `SET NX PX` operation, which
     * ensures that the lock is only acquired if it does not already exist, and
     * it automatically expires after a specified time to prevent deadlocks.
     *
     * <p><b>Example Use Case:</b> This is crucial for coordinating updates to shared resources
     * in a distributed system. For instance, when multiple instances of a service
     * try to update a shared counter for a global resource (e.g., inventory stock),
     * a distributed lock ensures that only one instance performs the update at a time,
     * preventing race conditions.</p>
     *
     * @param lockKey      The key for the lock (e.g., "lock:resourceId").
     * @param lockValue    A unique value for the lock to identify the lock holder (e.g., a UUID).
     * @param expireTimeMs The expiration time of the lock in milliseconds.
     * @return {@code true} if the lock was successfully acquired, {@code false} otherwise.
     */
    public boolean acquireLock(String lockKey, String lockValue, long expireTimeMs) {
        // Lua script for atomic lock acquisition
        // Returns 1 if lock acquired, 0 if already exists
        String script = "return redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2], 'NX') ~= false";

        DefaultRedisScript<Boolean> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Boolean.class);

        // Execute script
        return Boolean.TRUE.equals(redisTemplate.execute(
                redisScript,
                Collections.singletonList(lockKey),
                lockValue,                      // ARGV[1] -> lock value
                String.valueOf(expireTimeMs)    // ARGV[2] -> expiration in ms
        ));
    }

    /**
     * Releases a distributed lock using Redis.
     * This method uses a Lua script to ensure that the lock is only released by the
     * same client that acquired it, preventing other clients from prematurely releasing
     * a lock they do not own. The operation is atomic.
     *
     * @param lockKey   The key for the lock.
     * @param lockValue The unique value set when the lock was acquired.
     * @return {@code true} if the lock was successfully released, {@code false} otherwise.
     */
    public boolean releaseLock(String lockKey, String lockValue) {
        // Lua script to get the lock value and delete the key if it matches.
        String script = "if redis.call('GET', KEYS[1]) == ARGV[1] then " +
                "return redis.call('DEL', KEYS[1]) " +
                "else return 0 end";

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);

        // Execute the script. A return value of 1L indicates a successful deletion.
        Long result = redisTemplate.execute(redisScript,
                Collections.singletonList(lockKey), lockValue);
        return result != null && result == 1L;
    }

    /**
     * Invalidates a cache key and broadcasts an invalidation event.
     * This method first deletes the key from the local cache instance and then
     * publishes a message to a Redis Pub/Sub channel. Other services subscribed
     * to this channel can listen for the event and invalidate their own local caches,
     * ensuring consistency across a distributed system.
     *
     * <p><b>Example Use Case:</b> This is necessary when multiple microservices or application instances
     * are sharing a single cache. For example, when a user updates their profile on one service,
     * that service can broadcast an invalidation event. Other services will receive this event
     * and know to remove the stale data from their own local caches, ensuring all services
     * are working with the most up-to-date information.</p>
     *
     * @param key The key to be invalidated.
     */
    public void invalidateCache(String key) {
        // Delete the key from the local cache instance.
        redisTemplate.delete(key);
        // Publish the invalidation event to a Redis channel.
        redisTemplate.convertAndSend("cache_invalidation", key);
    }

    /**
     * A placeholder interface representing a data source, such as a database repository.
     * This is used to demonstrate the interaction between the cache service and a
     * persistence layer.
     */
    public interface DataSource {
        void save(String key, Object value);

        Object findByKey(String key);
    }
}