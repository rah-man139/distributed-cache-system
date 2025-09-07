package com.cache.service.impl;

import com.cache.service.CacheConsistencyService;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * A mock implementation of the {@link CacheConsistencyService.DataSource} interface.
 * This class simulates a database using an in-memory {@link ConcurrentHashMap} for demonstration
 * and testing purposes. It includes artificial delays to mimic real-world database latency.
 */
@Component
public class MockDataSource implements CacheConsistencyService.DataSource {

    private final Map<String, Object> database = new ConcurrentHashMap<>();

    /**
     * Simulates a database save operation.
     * It adds the key-value pair to the in-memory map and includes a small delay
     * to simulate network and I/O latency.
     *
     * @param key The key to save.
     * @param value The value associated with the key.
     */
    @Override
    public void save(String key, Object value) {
        System.out.println("MockDataSource: Saving to database - " + key + " = " + value);

        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        database.put(key, value);
        System.out.println("MockDataSource: Successfully saved to database");
    }

    /**
     * Simulates a database read operation.
     * It retrieves a value from the in-memory map and adds a small delay
     * to simulate database read latency.
     *
     * @param key The key to look up.
     * @return The value associated with the key, or {@code null} if not found.
     */
    @Override
    public Object findByKey(String key) {
        System.out.println("MockDataSource: Reading from database - " + key);

        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Object value = database.get(key);
        System.out.println("MockDataSource: Found in database - " + value);
        return value;
    }

    /**
     * Returns a copy of all data stored in the mock database.
     * This is useful for testing and verification.
     *
     * @return A map containing all key-value pairs in the database.
     */
    public Map<String, Object> getAllData() {
        return new ConcurrentHashMap<>(database);
    }

    /**
     * Clears all data from the mock database.
     * This is useful for resetting the state between tests.
     */
    public void clearDatabase() {
        database.clear();
        System.out.println("MockDataSource: Database cleared");
    }

    /**
     * Checks if the mock database contains a specific key.
     *
     * @param key The key to check for.
     * @return {@code true} if the key exists, {@code false} otherwise.
     */
    public boolean containsKey(String key) {
        return database.containsKey(key);
    }

    /**
     * Returns the number of elements in the mock database.
     *
     * @return The size of the database.
     */
    public int size() {
        return database.size();
    }
}
