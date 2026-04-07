# Tiny URL

A small URL-shortening service: long URLs are turned into short, shareable links; visiting the short link redirects the browser to the original URL.

## Problem this solves

Long URLs are awkward to share, easy to break across lines, and wasteful in SMS or printed material. A **tiny URL** service maps each long URL to a **short code** (here, exactly **7 characters**) and stores that mapping so clients can resolve it quickly. At scale you also need **unique IDs without collisions across app instances**, **durable storage**, and **fast reads**—this project addresses those with ZooKeeper-backed ID ranges, Cassandra, and Redis caching.

## High-level architecture

| Piece | Role |
|--------|------|
| **ZooKeeper + Curator** | Centralized, atomic counter extended in **ranges** so each instance mostly allocates IDs locally. |
| **Base62 encoding** | Maps a numeric ID to a fixed **7-character** string (`0-9`, `A-Z`, `a-z`). |
| **Cassandra** | Durable store: `short_code → original_url`. |
| **Redis** | Cache on read: after a Cassandra miss (or on write), URLs are cached with a TTL. |
| **Spring Boot Web** | `POST /shorten` to create links; `GET /{7-char-code}` returns **302 Found** to the original URL. |

## Core behavior (algorithms and design)

### 1. Distributed IDs without hammering ZooKeeper

Each **short code** is derived from a **monotonic numeric ID**. Issuing one ZooKeeper write per URL would not scale. The service uses Curator’s **`DistributedAtomicLong`** on a configured znode and, on each claim, atomically adds a **range** (for example 10,000) to the shared counter. The instance then hands out IDs from that range using a **local counter** until the range is exhausted, then claims the next range.

- **Why it matters:** ZooKeeper stays the source of truth for “no two instances reuse the same ID block,” while **throughput** stays high because most increments are in-memory.
- **Startup:** The first range is claimed during application startup (`@PostConstruct`), after ensuring the **parent znode** of the counter path exists so the leaf node can be created safely.

### 2. Base62 fixed-width encoding (7 characters)

IDs are encoded in **base 62** with a fixed alphabet: digits, then uppercase, then lowercase letters. The encoder produces **exactly 7 characters**, zero-padded with the first alphabet symbol (`0`) so codes are uniform length.

- **Capacity:** \(62^7 - 1\) distinct non-negative IDs fit in seven characters (on the order of trillions of URLs before you must widen the encoding or change strategy).
- **Property:** Encoding is deterministic: the same ID always yields the same short string.

### 3. Read path: cache-aside (lazy cache)

On **redirect**:

1. Look up **Redis** by short code.
2. If missing, load from **Cassandra**, then **populate Redis** with a TTL so repeat hits avoid the database.

On **shorten**, the mapping is written to Cassandra and the cache is **primed** so the first redirect is often already cached.

### 4. HTTP API

- **`POST /shorten`**  
  - Body: JSON `{"originalUrl":"<absolute http(s) URL>"}`  
  - Response: `201 Created` with `{"shortUrl":"..."}` (base URL from config; see below).

- **`GET /{code}`** where `{code}` is **exactly 7** base62 characters  
  - **302 Found** with `Location` set to the stored original URL, or **404** if unknown.

## Prerequisites

- **Java 21** (Gradle toolchain in `build.gradle`)
- **Docker** and **Docker Compose** (for Cassandra, Redis, ZooKeeper locally)

## Run locally

### 1. Start infrastructure

From the project root:

```bash
docker compose up -d
```

This starts:

- **Cassandra** on `localhost:9042`
- **Redis** on `localhost:6379`
- **ZooKeeper** on `localhost:2181`

A one-shot **`cassandra-init`** service waits for Cassandra to be healthy, then runs `init/cassandra/init.cql` to create the `tinyurl` keyspace and `url_mapping` table.

Check containers:

```bash
docker compose ps
```

### 2. Run the application

```bash
./gradlew bootRun
```

Default configuration in `src/main/resources/application.yml` expects services on `127.0.0.1` with:

- Cassandra keyspace **`tinyurl`**, local datacenter **`datacenter1`** (matches `docker-compose.yml`)
- Redis and ZooKeeper as above
- Public short links as **`http://localhost:8080`** (`tiny-url.public-base-url`)

Override with environment variables when needed, for example:

```bash
export ZOOKEEPER_URL=127.0.0.1:2181
export TINY_URL_PUBLIC_BASE=http://localhost:8080
./gradlew bootRun
```

### 3. Run tests

```bash
./gradlew test
```

Note: `TinyUrlApplicationTests` is a **context load** test; full integration tests against real Cassandra/Redis/ZooKeeper are not required for that test to exist, but your environment must satisfy Spring Boot’s test auto-configuration if you extend tests.

## Test the API manually

With the app listening on port **8080**:

**Create a short URL**

```bash
curl -sS -X POST http://localhost:8080/shorten \
  -H 'Content-Type: application/json' \
  -d '{"originalUrl":"https://example.com/path?query=1"}'
```

Example response:

```json
{"shortUrl":"http://localhost:8080/0000000"}
```

**Follow the redirect** (show headers only):

```bash
curl -sS -o /dev/null -D - "http://localhost:8080/0000000"
```

You should see **`HTTP/1.1 302`** and a **`Location:`** header pointing at the original URL.

**Unknown code**

```bash
curl -sS -o /dev/null -w "%{http_code}\n" http://localhost:8080/aaaaaaa
```

Expect **`404`** if that code was never issued.

## Configuration reference (short)

| Area | Property prefix / notes |
|------|-------------------------|
| ZooKeeper | `zookeeper.*` — URL, client exponential backoff, counter path, range size, retries for the atomic long |
| App URLs | `tiny-url.public-base-url` — prefix returned in `shortUrl` |
| Cache | `tiny-url.cache.ttl-hours` — Redis entry TTL |
| Cassandra / Redis | Standard `spring.cassandra.*` and `spring.data.redis.*` (see `application.yml`) |

## Project layout (main code)

- `encoding/Base62Encoder` — 7-character base62 encoding  
- `id/ZookeeperRangeIdAllocator` — range allocation via `DistributedAtomicLong`  
- `config/ZookeeperProperties` — typed ZooKeeper-related settings  
- `service/UrlService` — shorten, resolve, Redis cache-aside  
- `web/ShortenController`, `web/RedirectController` — REST and 302 redirect  

## License

This repository does not include a license file by default; add one if you intend to distribute or open-source the project.
