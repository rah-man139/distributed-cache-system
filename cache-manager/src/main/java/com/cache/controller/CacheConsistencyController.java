package com.cache.controller;

import com.cache.service.CacheConsistencyService;
import com.cache.service.impl.MockDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * A Spring REST Controller for demonstrating and testing various cache consistency patterns
 * and distributed locking mechanisms. This controller exposes several endpoints that
 * interact with the {@link CacheConsistencyService} and {@link MockDataSource} to
 * simulate real-world cache operations.
 */
@RestController
@RequestMapping("/api/cache/consistency")
public class CacheConsistencyController {

    @Autowired
    private CacheConsistencyService consistencyService;

    @Autowired
    private MockDataSource mockDataSource;

    /**
     * Tests the **Write-Through** cache pattern.
     * This endpoint simulates a synchronous update where data is written to the database first,
     * then to the cache. The response includes the execution time to demonstrate the
     * combined latency of both operations.
     *
     * <p><b>Example Use Case:</b> Updating a user's critical data, such as their email address
     * or a financial transaction, where both the primary database and the cache must be
     * immediately consistent.</p>
     *
     * @param key The key for the data to be written.
     * @param value The value to be written.
     * @return A {@link ResponseEntity} containing the status and details of the operation.
     */
    @PostMapping("/write-through")
    public ResponseEntity<Map<String, Object>> testWriteThrough(
            @RequestParam String key,
            @RequestBody Object value) {

        Map<String, Object> result = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            consistencyService.writeThrough(key, value, mockDataSource);
            long endTime = System.currentTimeMillis();

            result.put("status", "success");
            result.put("pattern", "write-through");
            result.put("key", key);
            result.put("value", value);
            result.put("execution_time_ms", endTime - startTime);
            result.put("database_contains_key", mockDataSource.containsKey(key));
            result.put("message", "Data written to database first, then cache");

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            result.put("execution_time_ms", System.currentTimeMillis() - startTime);
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Tests the **Write-Behind** (or Write-Back) cache pattern.
     * This endpoint simulates a very fast write operation by writing data to the cache
     * and queuing the database write for asynchronous processing. The response shows the
     * minimal execution time and the updated queue size.
     *
     * <p><b>Example Use Case:</b> High-volume, non-critical data writes like user activity logging,
     * session updates, or click tracking, where it's acceptable for the database to be
     * eventually consistent.</p>
     *
     * @param key The key for the data.
     * @param value The value to be written.
     * @return A {@link ResponseEntity} with the operation details.
     */
    @PostMapping("/write-behind")
    public ResponseEntity<Map<String, Object>> testWriteBehind(
            @RequestParam String key,
            @RequestBody Object value) {

        Map<String, Object> result = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            consistencyService.writeBehind(key, value);
            long endTime = System.currentTimeMillis();

            result.put("status", "success");
            result.put("pattern", "write-behind");
            result.put("key", key);
            result.put("value", value);
            result.put("execution_time_ms", endTime - startTime);
            result.put("queue_size", consistencyService.getWriteBehindQueueSize());
            result.put("message", "Data written to cache immediately, queued for async database write");

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Processes the write-behind queue.
     * This endpoint simulates a scheduled background job that dequeues items from the
     * Redis list and persists them to the database. It reports on the number of items
     * processed and the final size of the database.
     *
     * <p><b>Example Use Case:</b> A dedicated worker process that periodically runs to
     * flush all queued data from Redis into the main database, ensuring data durability.</p>
     *
     * @return A {@link ResponseEntity} with the processing statistics.
     */
    @PostMapping("/process-write-behind-queue")
    public ResponseEntity<Map<String, Object>> processWriteBehindQueue() {
        Map<String, Object> result = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            long queueSizeBefore = consistencyService.getWriteBehindQueueSize();
            consistencyService.processWriteBehindQueue(mockDataSource);
            long queueSizeAfter = consistencyService.getWriteBehindQueueSize();
            long endTime = System.currentTimeMillis();

            result.put("status", "success");
            result.put("queue_size_before", queueSizeBefore);
            result.put("queue_size_after", queueSizeAfter);
            result.put("processed_items", queueSizeBefore - queueSizeAfter);
            result.put("execution_time_ms", endTime - startTime);
            result.put("database_size", mockDataSource.size());

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Tests the **Cache-Aside** pattern with versioning.
     * This endpoint retrieves a specific version of data. On the first call, it simulates
     * a cache miss and fetches from the mock database. Subsequent calls for the same
     * version will result in a fast cache hit.
     *
     * <p><b>Example Use Case:</b> A document or product management system where different
     * versions of an entity can exist simultaneously. The versioned key (`key:vX`) ensures
     * that users retrieve the exact version they need without serving stale data.</p>
     *
     * @param key The base key of the data.
     * @param version The version number of the data.
     * @return A {@link ResponseEntity} with the retrieved value and execution time.
     */
    @GetMapping("/versioned/{key}")
    public ResponseEntity<Map<String, Object>> testVersionedCache(
            @PathVariable String key,
            @RequestParam(defaultValue = "1") String version) {

        Map<String, Object> result = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            Object value = consistencyService.readWithVersioning(key, version);
            long endTime = System.currentTimeMillis();

            result.put("status", "success");
            result.put("pattern", "versioned-cache");
            result.put("key", key);
            result.put("version", version);
            result.put("versioned_key", key + ":v" + version);
            result.put("value", value);
            result.put("execution_time_ms", endTime - startTime);
            result.put("message", "Retrieved versioned cache entry");

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Tests the **Distributed Locking** mechanism.
     * This endpoint attempts to acquire a lock, holds it for a short duration to simulate
     * a critical operation, and then releases it. The response indicates whether the
     * lock was successfully acquired and released.
     *
     * <p><b>Example Use Case:</b> Performing a transactional update on a shared resource,
     * like decrementing inventory stock. The lock prevents multiple service instances
     * from performing the same operation simultaneously, avoiding a race condition.</p>
     *
     * @param lockKey The key for the lock.
     * @param expireTimeMs The time in milliseconds before the lock automatically expires.
     * @return A {@link ResponseEntity} with the lock operation's outcome.
     */
    @PostMapping("/distributed-lock")
    public ResponseEntity<Map<String, Object>> testDistributedLock(
            @RequestParam String lockKey,
            @RequestParam(defaultValue = "5000") long expireTimeMs) {

        Map<String, Object> result = new HashMap<>();
        String lockValue = UUID.randomUUID().toString();
        long startTime = System.currentTimeMillis();

        try {
            // Try to acquire lock
            boolean lockAcquired = consistencyService.acquireLock(lockKey, lockValue, expireTimeMs);

            if (lockAcquired) {
                result.put("lock_acquired", true);
                result.put("lock_value", lockValue);
                result.put("message", "Lock acquired successfully");

                // Simulate some work
                Thread.sleep(1000);

                // Release lock
                boolean lockReleased = consistencyService.releaseLock(lockKey, lockValue);
                result.put("lock_released", lockReleased);

                if (lockReleased) {
                    result.put("message", result.get("message") + " and released successfully");
                }
            } else {
                result.put("lock_acquired", false);
                result.put("message", "Failed to acquire lock - already held by another process");
            }

            long endTime = System.currentTimeMillis();
            result.put("status", "success");
            result.put("lock_key", lockKey);
            result.put("expire_time_ms", expireTimeMs);
            result.put("execution_time_ms", endTime - startTime);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Tests concurrent access to a distributed lock.
     * This endpoint creates multiple concurrent requests that all attempt to acquire the
     * same lock. It counts how many requests are successful in acquiring and releasing the lock,
     * demonstrating the lock's ability to prevent race conditions.
     *
     * <p><b>Example Use Case:</b> Testing the robustness of a locking system under heavy contention,
     * for example, during a flash sale where many users try to purchase the same limited-stock item.</p>
     *
     * @param lockKey The key for the lock to be tested.
     * @param concurrentRequests The number of concurrent requests to simulate.
     * @return A {@link ResponseEntity} with the test results, including the number of successful
     * lock acquisitions.
     */
    @PostMapping("/concurrent-lock-test")
    public ResponseEntity<Map<String, Object>> testConcurrentLock(
            @RequestParam String lockKey,
            @RequestParam(defaultValue = "3") int concurrentRequests) {

        Map<String, Object> result = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            // Create multiple concurrent lock attempts
            CompletableFuture<Boolean>[] futures = new CompletableFuture[concurrentRequests];

            for (int i = 0; i < concurrentRequests; i++) {
                final int requestId = i;
                futures[i] = CompletableFuture.supplyAsync(() -> {
                    String lockValue = "request-" + requestId + "-" + UUID.randomUUID();
                    boolean acquired = consistencyService.acquireLock(lockKey, lockValue, 2000);

                    if (acquired) {
                        try {
                            // Hold lock for 500ms
                            Thread.sleep(500);
                            return consistencyService.releaseLock(lockKey, lockValue);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                    return false;
                });
            }

            // Wait for all futures to complete
            CompletableFuture.allOf(futures).join();

            // Count successful acquisitions
            int successfulAcquisitions = 0;
            for (CompletableFuture<Boolean> future : futures) {
                if (future.get()) {
                    successfulAcquisitions++;
                }
            }

            long endTime = System.currentTimeMillis();

            result.put("status", "success");
            result.put("lock_key", lockKey);
            result.put("concurrent_requests", concurrentRequests);
            result.put("successful_acquisitions", successfulAcquisitions);
            result.put("execution_time_ms", endTime - startTime);
            result.put("message", "Only one request should succeed in acquiring the lock");

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Tests **Cache Invalidation** using Redis Pub/Sub.
     * This endpoint simulates a service invalidating a cache entry. It deletes the entry
     * from its local cache and publishes a message to a Redis channel, allowing other
     * services to receive the event and invalidate their own caches.
     *
     * <p><b>Example Use Case:</b> A multi-instance microservice architecture where updating data
     * on one service instance requires all other instances to refresh their cache to prevent
     * them from serving stale data.</p>
     *
     * @param key The key to be invalidated.
     * @return A {@link ResponseEntity} confirming the invalidation.
     */
    @PostMapping("/invalidate/{key}")
    public ResponseEntity<Map<String, Object>> testCacheInvalidation(@PathVariable String key) {
        Map<String, Object> result = new HashMap<>();

        try {
            consistencyService.invalidateCache(key);

            result.put("status", "success");
            result.put("key", key);
            result.put("message", "Cache invalidated and event published");

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * Gets the current status of the mock database and the write-behind queue.
     * This is a utility endpoint used for testing and debugging.
     *
     * @return A {@link ResponseEntity} with the database size, contents, and queue size.
     */
    @GetMapping("/database-status")
    public ResponseEntity<Map<String, Object>> getDatabaseStatus() {
        Map<String, Object> result = new HashMap<>();

        result.put("database_size", mockDataSource.size());
        result.put("database_contents", mockDataSource.getAllData());
        result.put("write_behind_queue_size", consistencyService.getWriteBehindQueueSize());

        return ResponseEntity.ok(result);
    }

    /**
     * Clears all data from the mock database.
     * This is a utility endpoint for resetting the state of the database for
     * subsequent tests.
     *
     * @return A {@link ResponseEntity} confirming that the database has been cleared.
     */
    @DeleteMapping("/clear-database")
    public ResponseEntity<Map<String, Object>> clearDatabase() {
        Map<String, Object> result = new HashMap<>();

        mockDataSource.clearDatabase();

        result.put("status", "success");
        result.put("message", "Database cleared");
        result.put("database_size", mockDataSource.size());

        return ResponseEntity.ok(result);
    }
}
