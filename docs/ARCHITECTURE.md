# Architecture Guide

## Overview

The Bollywood Songs Downloader is built around three core concerns:

1. **Crawling** — discovering song URLs from target websites
2. **Downloading** — streaming binary audio files to disk
3. **Orchestration** — managing the queue, retries, and lifecycle state

---

## Component Roles

### Config Layer

| Class | Responsibility |
|---|---|
| `ThreadPoolConfig` | Creates two `ThreadPoolTaskExecutor` beans — `crawlExecutor` (I/O-light) and `downloadExecutor` (binary streaming) |
| `HttpClientConfig` | Creates a single shared `HttpClient` configured for HTTP/2, redirect-following, and timeout |
| `AppProperties` | Binds all `downloader.*` properties from `application.properties` with JSR-303 validation |

### Model Layer

| Class | Responsibility |
|---|---|
| `Song` | JPA entity holding song metadata, download URL, local path, and lifecycle status |
| `DownloadStatus` | Enum: `PENDING → QUEUED → IN_PROGRESS → COMPLETED / FAILED / CANCELLED / RETRYING` |
| `CrawlSession` | JPA entity tracking per-run crawl metrics (pages visited, songs found, duration) |
| `CrawlStatus` | Enum: `RUNNING → COMPLETED / FAILED / STOPPED` |

### Repository Layer

| Class | Responsibility |
|---|---|
| `SongRepository` | CRUD + custom FIFO pending query + bulk retry-reset JPQL |
| `CrawlSessionRepository` | CRUD + recent sessions query |

### Service Layer

| Class | Responsibility |
|---|---|
| `CrawlService` | Async BFS crawler — fetches HTML, delegates to `SongParser`, submits songs for download |
| `DownloadService` | Async file downloader — streams HTTP response body to a temp file, then atomic-moves |
| `DownloadQueueService` | Scheduled poller every 30 s — dispatches PENDING songs; `retryFailedSongs()` manual retry |

### Web Layer

| Class | Responsibility |
|---|---|
| `CrawlController` | `POST /api/v1/crawl/start`, queue stats, retry trigger |
| `SongController` | Paginated listing, movie/status filters, per-song download trigger |
| `GlobalExceptionHandler` | RFC-7807 ProblemDetail for validation errors and unexpected exceptions |

### Utility Layer

| Class | Responsibility |
|---|---|
| `SongParser` | Dual-strategy Jsoup parser: structured CSS-selector extraction + heuristic MP3-URL scan |

---

## Data Flow

```
HTTP POST /api/v1/crawl/start
         │
         ▼
   CrawlController
         │
         ▼ (returns 202 Accepted immediately)
   CrawlService.crawl()        ← [crawlExecutor thread]
         │
         ├── Concurrent BFS: CompletableFuture.allOf(page futures)
         │
         │   Per page:
         │   ├── HttpClient.send() → HTML string
         │   ├── Jsoup.parse()
         │   ├── SongParser.extractSongs() → List<Song>
         │   ├── SongRepository.save() (for new songs only)
         │   └── DownloadService.downloadSong()  ← [downloadExecutor thread]
         │           │
         │           ├── HttpClient.send() → InputStream
         │           ├── Files.copy() → temp file
         │           ├── Files.move() → output/Movie/Title.mp3  (atomic)
         │           └── SongRepository.save() with COMPLETED status
         │
         └── CrawlSession saved with final stats
```

---

## Database Schema

### `songs` table

| Column | Type | Description |
|---|---|---|
| `id` | BIGINT PK | Auto-generated |
| `title` | VARCHAR(255) | Song title |
| `movie_name` | VARCHAR(255) | Movie name (indexed) |
| `artist` | VARCHAR(255) | Singer(s) |
| `music_director` | VARCHAR(255) | Composer |
| `album_year` | INT | Release year |
| `duration_seconds` | INT | Duration |
| `file_size_bytes` | BIGINT | Downloaded file size |
| `quality` | VARCHAR(20) | e.g. "320kbps" |
| `language` | VARCHAR(50) | Default "Hindi" |
| `source_url` | VARCHAR(2048) | Page where song was found |
| `download_url` | VARCHAR(2048) | Direct .mp3 URL |
| `local_file_path` | VARCHAR(1024) | Path on disk after download |
| `download_status` | VARCHAR(30) | Enum value (indexed) |
| `retry_count` | INT | Number of download attempts |
| `error_message` | VARCHAR(1024) | Last error detail |
| `created_at` | TIMESTAMP | Auto-set on insert |
| `updated_at` | TIMESTAMP | Auto-updated |

### `crawl_sessions` table

| Column | Type | Description |
|---|---|---|
| `id` | BIGINT PK | Auto-generated |
| `base_url` | VARCHAR(2048) | Seed URL |
| `pages_crawled` | INT | Pages visited |
| `songs_discovered` | INT | Songs found |
| `songs_downloaded` | INT | Songs completed |
| `songs_failed` | INT | Songs failed |
| `duration_ms` | BIGINT | Total crawl duration ms |
| `status` | VARCHAR(30) | Enum value |
| `error_message` | VARCHAR(1024) | If FAILED |
| `started_at` | TIMESTAMP | Session start |
| `finished_at` | TIMESTAMP | Session end |
