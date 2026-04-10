# API Reference

Base URL: `http://localhost:8080`

---

## Crawl Endpoints

### POST `/api/v1/crawl/start`

Starts a new async BFS crawl from the provided seed URL. Returns immediately (HTTP 202); the crawl runs in the background.

**Request Body:**

```json
{
  "seedUrl": "https://example-music-site.com/bollywood-songs"
}
```

**Response (202 Accepted):**

```json
{
  "message": "Crawl started",
  "seedUrl": "https://example-music-site.com/bollywood-songs",
  "status": "ASYNC — check /api/v1/queue/stats for progress"
}
```

---

### GET `/api/v1/crawl/queue/stats`

Returns a live snapshot of the download queue.

**Response (200 OK):**

```json
{
  "pending": 45,
  "queued": 12,
  "inProgress": 20,
  "completed": 312,
  "failed": 8,
  "cancelled": 2
}
```

---

### POST `/api/v1/crawl/retry-failed`

Resets FAILED songs to PENDING and re-dispatches them (only those below `max-retries` threshold).

**Response (200 OK):**

```json
{
  "retriedSongs": 8
}
```

---

## Song Endpoints

### GET `/api/v1/songs`

Returns a paginated list of all songs.

**Query Parameters:**

| Param | Default | Description |
|---|---|---|
| `page` | 0 | Page number |
| `size` | 20 | Elements per page |
| `sort` | `createdAt,desc` | Sort field and direction |

**Response (200 OK):**

```json
{
  "content": [
    {
      "id": 1,
      "title": "Tujhe Dekha To",
      "movieName": "Dilwale Dulhania Le Jayenge",
      "artist": "Lata Mangeshkar",
      "musicDirector": "Jatin-Lalit",
      "albumYear": 1995,
      "quality": "320kbps",
      "language": "Hindi",
      "fileSizeBytes": 8912043,
      "downloadStatus": "COMPLETED",
      "retryCount": 0,
      "createdAt": "2024-01-15T10:30:00",
      "updatedAt": "2024-01-15T10:31:05"
    }
  ],
  "totalElements": 312,
  "totalPages": 16,
  "number": 0,
  "size": 20
}
```

---

### GET `/api/v1/songs/{id}`

Returns a single song by its database ID.

**Response (200 OK):** Same as a single element from the list above.

**Response (404 Not Found):**

```json
{
  "type": "https://api.bollywoodsongs.example.com/errors/validation",
  "title": "Not Found",
  "status": 404,
  "detail": "Song not found: 999"
}
```

---

### GET `/api/v1/songs/by-movie?movie={name}`

Returns all songs from the specified movie (case-insensitive).

**Example:** `GET /api/v1/songs/by-movie?movie=Kabhi+Khushi+Kabhie+Gham`

---

### GET `/api/v1/songs/by-status?status={status}`

Filters songs by download status. Valid values: `PENDING`, `QUEUED`, `IN_PROGRESS`, `COMPLETED`, `FAILED`, `CANCELLED`, `RETRYING`.

---

### POST `/api/v1/songs/{id}/download`

Manually re-triggers download for a specific song. Useful for manual retry outside the scheduled polling.

**Response (202 Accepted):** Updated `SongResponse` with `downloadStatus: "PENDING"`.

---

## Error Response Format

All errors follow RFC-7807 Problem Details:

```json
{
  "type": "https://api.bollywoodsongs.example.com/errors/validation",
  "title": "Validation Failed",
  "status": 400,
  "detail": "seedUrl: Seed URL must start with http:// or https://",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

---

## Monitoring Endpoints (Spring Actuator)

| URL | Description |
|---|---|
| `/actuator/health` | App health + DB + disk space |
| `/actuator/metrics` | JVM, HTTP, executor metrics |
| `/actuator/threaddump` | Thread dump — useful for debugging pool usage |
| `/actuator/info` | App version info |
