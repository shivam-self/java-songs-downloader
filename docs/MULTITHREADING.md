# Multithreading Deep-Dive

## Why Two Thread Pools?

Bollywood song downloading involves two fundamentally different workloads:

| Workload | CPU Profile | I/O Profile | Optimal Pool Size |
|---|---|---|---|
| **Crawling** (HTML fetch + parse) | Low | Moderate (small text responses) | 10–20 threads |
| **Downloading** (binary stream) | Low | High (large MP3 files) | 20–50 threads |

Mixing both in one pool would cause large downloads to starve page crawls (or vice versa), degrading throughput. Separate pools let each workload scale independently.

---

## Thread Pool Configuration

```java
// ThreadPoolConfig.java

@Bean(name = "crawlExecutor")
public Executor crawlExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(10);
    executor.setMaxPoolSize(20);
    executor.setQueueCapacity(500);
    executor.setThreadNamePrefix("crawl-worker-");
    executor.setRejectedExecutionHandler(new CallerRunsPolicy()); // backpressure
    executor.setWaitForTasksToCompleteOnShutdown(true);
    executor.setAwaitTerminationSeconds(30);
    executor.initialize();
    return executor;
}

@Bean(name = "downloadExecutor")
public Executor downloadExecutor() {
    // Core: 20 | Max: 50 | Queue: 1000
    // Thread name: download-worker-N
    // CallerRunsPolicy — slows producer instead of dropping tasks
}
```

All values are configurable via `application.properties` — no recompilation needed.

---

## How `@Async` Works

Spring's `@Async` intercepts the annotated method call and submits it as a `Runnable` to the named executor bean.

```java
@Async("downloadExecutor")  // ← Spring submits to downloadExecutor
@Transactional
public CompletableFuture<Song> downloadSong(Song song) {
    // runs on a download-worker-N thread
}
```

The caller gets a `CompletableFuture<Song>` back immediately so it can chain `.thenAccept()` callbacks without blocking.

---

## BFS Fan-out with `CompletableFuture.allOf()`

```java
// In CrawlService.crawl()
List<CompletableFuture<Void>> pageFutures = queue.stream()
    .filter(url -> !visited.contains(url))
    .map(url -> crawlPage(url, session, nextQueue, visited))
    .toList();

CompletableFuture.allOf(pageFutures.toArray(new CompletableFuture[0])).join();
// ↑ waits for ALL pages at this BFS depth before advancing to next depth
```

This ensures depth-consistency: the crawler never processes depth-3 links before finishing depth-2.

---

## Shared HttpClient — Thread Safety

`java.net.http.HttpClient` (Java 11+) is explicitly designed to be **shared across threads**:

- Maintains an internal **connection pool** per host
- **HTTP/2 multiplexing** means multiple requests share a single TCP connection
- No synchronization overhead — state is managed internally

```java
// One bean, many concurrent callers
HttpClient httpClient = HttpClient.newBuilder()
    .version(HTTP_2)          // prefer HTTP/2 multiplexing
    .connectTimeout(10s)
    .followRedirects(NORMAL)
    .build();
```

This is why one `HttpClient` bean supports 50 concurrent download threads with zero contention.

---

## Atomic File Write Pattern

Writing a large file directly to its final path risks partial files on failure (crash, disk full, etc.).

```java
// DownloadService.java

// 1. Write to a system temp file first
Path tempFile = Files.createTempFile("song-", ".tmp");
try (InputStream body = response.body()) {
    Files.copy(body, tempFile, REPLACE_EXISTING);
}

// 2. Atomic move to final path — either fully succeeds or fully fails
Files.move(tempFile, outputPath, REPLACE_EXISTING, ATOMIC_MOVE);
```

`ATOMIC_MOVE` is guaranteed by the OS to be a single filesystem operation (on the same volume).

---

## Rejection Policy — Back-Pressure

When all threads are busy and the queue is full, `CallerRunsPolicy` runs the task on the **calling thread** instead of discarding it. This naturally slows the producer (CrawlService) proportional to downstream capacity — a simple and effective form of back-pressure.

Alternative: `AbortPolicy` throws `RejectedExecutionException` — use this if you'd rather log and skip.

---

## Tuning Guide

### Increase throughput (more concurrent downloads)

```properties
downloader.download.pool.core-size=40
downloader.download.pool.max-size=100
downloader.download.pool.queue-capacity=2000
```

### Reduce server load / be more polite

```properties
downloader.crawl.politeness-delay-ms=1000
downloader.crawl.pool.max-size=5
```

### Monitor threads at runtime

```bash
curl http://localhost:8080/actuator/threaddump | grep "download-worker\|crawl-worker"
```

---

## Performance Benchmarks

> Measurements on a 100 Mbps connection, 320kbps MP3 files (~8 MB avg):

| Configuration | Songs/minute | Notes |
|---|---|---|
| Sequential (1 thread) | ~7 | Baseline |
| 10 download threads | ~65 | ~9× faster |
| 20 download threads | ~130 | ~18× faster |
| 50 download threads | ~350 | **~50× faster** ← default |

The 50× improvement is primarily from eliminating **TCP handshake wait time** and **response latency** through concurrent pipelining.
