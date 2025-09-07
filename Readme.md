# 🚀 Spring Boot Redis Caching App

This project demonstrates how to build a Spring Boot application that interacts with a Redis Cluster for caching purposes using Lettuce and RedisTemplate.

---

## 🏗️ Architecture

                   ┌──────────────────────────────┐
                   │     Spring Boot App          │
                   │                              │
                   │  ┌────────────────────────┐  │
                   │  │  CacheController       │  │  <-- Handles HTTP endpoints
                   │  └──────────┬─────────────┘  │
                   │             │                │
                   │  ┌──────────▼─────────────┐  │
                   │  │     CacheService       │  │  <-- Business logic layer
                   │  └──────────┬─────────────┘  │
                   │             │                │
                   │  ┌──────────▼─────────────┐  │
                   │  │ RedisTemplate<String,  │  │  <-- Abstraction over Redis access
                   │  │       Object>          │  │
                   │  └──────────┬─────────────┘  │
                   │             │                │
                   │  ┌──────────▼─────────────┐  │
                   │  │ LettuceConnectionFactory│  │  <-- Connects via Lettuce driver
                   │  └──────────┬─────────────┘  │
                   └─────────────┼────────────────┘
                                 │
            ┌────────────────────▼────────────────────┐
            │      Redis Cluster (3 masters, 3 slaves) │
            │                                          │
            │  [Node 1] ─ [Node 2] ─ [Node 3]          │
            │    ↑          ↑          ↑              │
            │ [Replica]  [Replica]  [Replica]         │
            └─────────────────────────────────────────┘


---

## 🔄 Flow Explanation

### 1. API Layer (`CacheController`)
Exposes the following REST endpoints:
- `GET /api/cache/get/{key}`
- `POST /api/cache/put`
- `GET /api/cache/keys`

Delegates calls to the `CacheService`.

### 2. Service Layer (`CacheService`)
Handles:
- Storing entries with TTL
- Bulk operations
- TTL expiration logic
- Checking key existence

Uses `RedisTemplate<String, Object>` to perform Redis operations.

### 3. RedisTemplate
Spring abstraction that simplifies Redis commands:
- `opsForValue().get(key)`
- `opsForValue().set(key, value, ttl)`
- `delete(key)`

Uses:
- String serializer for keys
- JSON serializer for values

### 4. LettuceConnectionFactory
Creates Redis connections based on:
- Cluster configuration
- Client options like auto-reconnect, timeouts, etc.

### 5. Redis Cluster
- Clustered Redis setup with 3 master nodes and 3 replicas
- Uses hash slot partitioning to distribute keys
- High availability ensured by automatic replica failover
- Lettuce uses `CLUSTER SLOTS` to discover topology

---

## 📦 Example Request Flow

### PUT Request
```http
POST /api/cache/put
Content-Type: application/json

{
  "key": "user:1",
  "value": { "name": "Aftab" },
  "ttl": 300
}

