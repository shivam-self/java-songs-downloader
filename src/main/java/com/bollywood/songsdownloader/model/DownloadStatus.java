package com.bollywood.songsdownloader.model;

/**
 * Represents the lifecycle states of a song download task.
 *
 * <pre>
 * PENDING ──► QUEUED ──► IN_PROGRESS ──► COMPLETED
 *                │                           │
 *                └─────────────► FAILED ◄────┘
 *                                   │
 *                              RETRYING ──► IN_PROGRESS
 * </pre>
 */
public enum DownloadStatus {

    /** Song has been discovered but not yet added to the download queue. */
    PENDING,

    /** Song is waiting in the thread-pool queue for a worker to pick it up. */
    QUEUED,

    /** A worker thread is actively downloading this song. */
    IN_PROGRESS,

    /** Download finished successfully; file is saved locally. */
    COMPLETED,

    /** Download failed; see {@code errorMessage} on the Song entity. */
    FAILED,

    /** Max retries exceeded — will not be retried automatically. */
    CANCELLED,

    /** Scheduled for retry after a transient failure. */
    RETRYING
}
