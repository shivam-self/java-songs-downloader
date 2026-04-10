package com.bollywood.songsdownloader.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Represents a Bollywood song entity stored in the database.
 *
 * <p>Each {@code Song} record holds metadata extracted during the crawl phase,
 * including the movie name, artist, album year, and the direct download URL.</p>
 */
@Entity
@Table(name = "songs", indexes = {
    @Index(name = "idx_song_movie", columnList = "movie_name"),
    @Index(name = "idx_song_status", columnList = "download_status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"downloadUrl"})
public class Song {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "movie_name", nullable = false, length = 255)
    private String movieName;

    @Column(name = "artist", length = 255)
    private String artist;

    @Column(name = "music_director", length = 255)
    private String musicDirector;

    @Column(name = "album_year")
    private Integer albumYear;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "quality", length = 20)
    private String quality;         // e.g. "128kbps", "320kbps"

    @Column(name = "language", length = 50)
    @Builder.Default
    private String language = "Hindi";

    @Column(name = "source_url", nullable = false, length = 2048)
    private String sourceUrl;

    @Column(name = "download_url", length = 2048)
    private String downloadUrl;

    @Column(name = "local_file_path", length = 1024)
    private String localFilePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "download_status", nullable = false, length = 30)
    @Builder.Default
    private DownloadStatus downloadStatus = DownloadStatus.PENDING;

    @Column(name = "retry_count")
    @Builder.Default
    private int retryCount = 0;

    @Column(name = "error_message", length = 1024)
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
