package com.cache.controller;

import com.cache.model.CacheStats;
import com.cache.service.CacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/cache")
@CrossOrigin(origins = "*")
public class CacheController {

    private static final Logger logger = LoggerFactory.getLogger(CacheController.class);

    @Autowired
    private CacheService cacheService;

    // ===========================================
    // HEALTH CHECK
    // ===========================================
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "Distributed Cache Manager");
        response.put("timestamp", System.currentTimeMillis());
        response.put("cacheSize", cacheService.size());
        return ResponseEntity.ok(response);
    }

    // ===========================================
    // BASIC CACHE OPERATIONS
    // ===========================================

    @PostMapping("/put")
    public ResponseEntity<Map<String, Object>> put(@RequestBody Map<String, Object> request) {
        try {
            String key = (String) request.get("key");
            Object value = request.get("value");
            Integer ttlSeconds = (Integer) request.get("ttl");

            if (key == null || key.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Key cannot be null or empty"));
            }

            if (ttlSeconds != null && ttlSeconds > 0) {
                cacheService.put(key, value, Duration.ofSeconds(ttlSeconds));
            } else {
                cacheService.put(key, value);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Value stored successfully");
            response.put("key", key);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in PUT operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to store value: " + e.getMessage()));
        }
    }

    @GetMapping("/get/{key}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable String key) {
        try {
            Optional<Object> value = cacheService.get(key);

            Map<String, Object> response = new HashMap<>();
            if (value.isPresent()) {
                response.put("found", true);
                response.put("key", key);
                response.put("value", value.get());
                response.put("ttl", cacheService.getTtl(key).getSeconds());
                return ResponseEntity.ok(response);
            } else {
                response.put("found", false);
                response.put("key", key);
                response.put("message", "Key not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

        } catch (Exception e) {
            logger.error("Error in GET operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve value: " + e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{key}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable String key) {
        try {
            boolean existed = cacheService.exists(key);
            cacheService.delete(key);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("key", key);
            response.put("existed", existed);
            response.put("message", existed ? "Key deleted successfully" : "Key did not exist");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in DELETE operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to delete key: " + e.getMessage()));
        }
    }

    @GetMapping("/exists/{key}")
    public ResponseEntity<Map<String, Object>> exists(@PathVariable String key) {
        try {
            boolean exists = cacheService.exists(key);

            Map<String, Object> response = new HashMap<>();
            response.put("key", key);
            response.put("exists", exists);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in EXISTS operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to check key existence: " + e.getMessage()));
        }
    }

    @PostMapping("/putAll")
    public ResponseEntity<Map<String, Object>> putAll(@RequestBody Map<String, Object> entries) {
        try {
            cacheService.putAll(entries);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "All entries stored successfully");
            response.put("count", entries.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in PUT_ALL operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to store entries: " + e.getMessage()));
        }
    }

    @PostMapping("/getAll")
    public ResponseEntity<Map<String, Object>> getAll(@RequestBody Set<String> keys) {
        try {
            Map<String, Object> values = cacheService.getAll(keys);

            Map<String, Object> response = new HashMap<>();
            response.put("requestedKeys", keys.size());
            response.put("foundKeys", values.size());
            response.put("values", values);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in GET_ALL operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve values: " + e.getMessage()));
        }
    }

    // ===========================================
    // CACHE MANAGEMENT
    // ===========================================

    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clear() {
        try {
            long sizeBefore = cacheService.size();
            cacheService.clear();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Cache cleared successfully");
            response.put("keysCleared", sizeBefore);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in CLEAR operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to clear cache: " + e.getMessage()));
        }
    }

    @GetMapping("/size")
    public ResponseEntity<Map<String, Object>> size() {
        try {
            long size = cacheService.size();

            Map<String, Object> response = new HashMap<>();
            response.put("size", size);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in SIZE operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get cache size: " + e.getMessage()));
        }
    }

    @GetMapping("/keys")
    public ResponseEntity<Map<String, Object>> keys(@RequestParam(defaultValue = "*") String pattern) {
        try {
            Set<String> keys = cacheService.keys(pattern);

            Map<String, Object> response = new HashMap<>();
            response.put("pattern", pattern);
            response.put("count", keys.size());
            response.put("keys", keys);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in KEYS operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get keys: " + e.getMessage()));
        }
    }

    // ===========================================
    // TTL OPERATIONS
    // ===========================================

    @PostMapping("/expire/{key}")
    public ResponseEntity<Map<String, Object>> expire(@PathVariable String key, @RequestParam int ttlSeconds) {
        try {
            cacheService.expire(key, Duration.ofSeconds(ttlSeconds));

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("key", key);
            response.put("ttl", ttlSeconds);
            response.put("message", "TTL set successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in EXPIRE operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to set TTL: " + e.getMessage()));
        }
    }

    @GetMapping("/ttl/{key}")
    public ResponseEntity<Map<String, Object>> getTtl(@PathVariable String key) {
        try {
            Duration ttl = cacheService.getTtl(key);

            Map<String, Object> response = new HashMap<>();
            response.put("key", key);
            response.put("ttl", ttl.getSeconds());
            response.put("exists", cacheService.exists(key));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in GET_TTL operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get TTL: " + e.getMessage()));
        }
    }

    // ===========================================
    // STATISTICS
    // ===========================================

    @GetMapping("/stats")
    public ResponseEntity<CacheStats> getStats() {
        try {
            CacheStats stats = cacheService.getStats();
            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            logger.error("Error in STATS operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===========================================
    // CACHE WARMING
    // ===========================================

    @PostMapping("/warm")
    public ResponseEntity<Map<String, Object>> warmCache(@RequestBody Map<String, Object> data) {
        try {
            cacheService.warmCache(data);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Cache warmed successfully");
            response.put("entriesLoaded", data.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error in WARM operation: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to warm cache: " + e.getMessage()));
        }
    }
}