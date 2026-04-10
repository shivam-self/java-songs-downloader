package com.bollywood.songsdownloader.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Tracks an individual crawl session including pages visited, songs found,
 * and success/failure counts.
 */
@Entity
@Table(name = "crawl_sessions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrawlSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "base_url", nullable = false, length = 2048)
    private String baseUrl;

    @Column(name = "pages_crawled")
    @Builder.Default
    private int pagesCrawled = 0;

    @Column(name = "songs_discovered")
    @Builder.Default
    private int songsDiscovered = 0;

    @Column(name = "songs_downloaded")
    @Builder.Default
    private int songsDownloaded = 0;

    @Column(name = "songs_failed")
    @Builder.Default
    private int songsFailed = 0;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private CrawlStatus status = CrawlStatus.RUNNING;

    @Column(name = "error_message", length = 1024)
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "started_at", updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;
}
