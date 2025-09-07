package com.cache.controller;

import com.cache.service.CacheMetricsService;
import com.cache.service.CachePolicyService;
import com.cache.service.impl.RedisCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/cache/management")
public class CacheManagementController {

    @Autowired
    private RedisCacheService cacheService;

    @Autowired
    private CacheMetricsService metricsService;

    @Autowired
    private CachePolicyService policyService;

    // Basic CRUD operations
    @PostMapping("/set")
    public ResponseEntity<String> setValue(
            @RequestParam String key,
            @RequestBody Object value,
            @RequestParam(required = false) Long ttlSeconds) {
        try {
            if (ttlSeconds != null) {
                cacheService.setValue(key, value, ttlSeconds, TimeUnit.SECONDS);
            } else {
                cacheService.setValue(key, value);
            }
            return ResponseEntity.ok("Value set successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/get/{key}")
    public ResponseEntity<Object> getValue(@PathVariable String key) {
        try {
            Object value = metricsService.getWithMetrics(key);
            if (value != null) {
                return ResponseEntity.ok(value);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @DeleteMapping("/delete/{key}")
    public ResponseEntity<String> deleteValue(@PathVariable String key) {
        try {
            cacheService.deleteValue(key);
            return ResponseEntity.ok("Key deleted successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/exists/{key}")
    public ResponseEntity<Boolean> keyExists(@PathVariable String key) {
        try {
            boolean exists = cacheService.hasKey(key);
            return ResponseEntity.ok(exists);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(false);
        }
    }

    // Bulk operations
    @PostMapping("/bulk-set")
    public ResponseEntity<String> setBulkValues(@RequestBody Map<String, Object> keyValuePairs) {
        try {
            keyValuePairs.forEach(cacheService::setValue);
            return ResponseEntity.ok("Bulk values set successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/bulk-get")
    public ResponseEntity<Map<String, Object>> getBulkValues(@RequestBody java.util.List<String> keys) {
        try {
            Map<String, Object> result = new java.util.HashMap<>();
            keys.forEach(key -> result.put(key, metricsService.getWithMetrics(key)));
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    // Cache policies
    @PostMapping("/set-with-ttl")
    public ResponseEntity<String> setWithTTL(
            @RequestParam String key,
            @RequestBody Object value,
            @RequestParam long ttlSeconds) {
        try {
            policyService.setWithTTL(key, value, ttlSeconds);
            return ResponseEntity.ok("Value set with TTL successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/evict-pattern")
    public ResponseEntity<Map<String, Object>> evictByPattern(@RequestParam String pattern) {
        try {
            long deletedCount = policyService.evictByPattern(pattern);
            Map<String, Object> result = Map.of(
                    "pattern", pattern,
                    "deleted_keys", deletedCount
            );
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    // Metrics and monitoring
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        try {
            Map<String, Object> stats = metricsService.getCacheStats();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> getMetrics() {
        try {
            Map<String, Object> metrics = metricsService.getPerformanceMetrics();
            return ResponseEntity.ok(metrics);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    @PostMapping("/reset-stats")
    public ResponseEntity<String> resetStats() {
        try {
            metricsService.resetMetrics();
            return ResponseEntity.ok("Statistics reset successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    // Cache management
    @PostMapping("/flush")
    public ResponseEntity<String> flushCache() {
        try {
            // Note: This is a dangerous operation in production
            // Consider adding authentication/authorization
            return ResponseEntity.ok("Flush operation would be implemented here");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        try {
            Map<String, Object> health = Map.of(
                    "status", "UP",
                    "cache_responsive", cacheService.hasKey("health-check-key"),
                    "timestamp", java.time.LocalDateTime.now()
            );
            return ResponseEntity.ok(health);
        } catch (Exception e) {
            Map<String, Object> health = Map.of(
                    "status", "DOWN",
                    "error", e.getMessage(),
                    "timestamp", java.time.LocalDateTime.now()
            );
            return ResponseEntity.status(500).body(health);
        }
    }
}