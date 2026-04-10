package com.bollywood.songsdownloader.repository;

import com.bollywood.songsdownloader.model.DownloadStatus;
import com.bollywood.songsdownloader.model.Song;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository for {@link Song} entities.
 *
 * <p>Provides standard CRUD operations plus domain-specific finders
 * and bulk-update queries used by the download engine.</p>
 */
@Repository
public interface SongRepository extends JpaRepository<Song, Long> {

    /** Find all songs in a particular download state. */
    List<Song> findByDownloadStatus(DownloadStatus status);

    /** Check if a song from a given source URL already exists. */
    boolean existsBySourceUrl(String sourceUrl);

    /** Find a song by its source URL. */
    Optional<Song> findBySourceUrl(String sourceUrl);

    /** Find songs belonging to a specific movie. */
    List<Song> findByMovieNameIgnoreCase(String movieName);

    /** Find songs by artist name (case-insensitive). */
    List<Song> findByArtistContainingIgnoreCase(String artist);

    /** Count songs by their download status. */
    long countByDownloadStatus(DownloadStatus status);

    /**
     * Bulk-reset FAILED songs to PENDING so they can be retried,
     * but only those within the allowed retry limit.
     */
    @Modifying
    @Query("""
        UPDATE Song s
        SET s.downloadStatus = 'PENDING', s.retryCount = s.retryCount + 1
        WHERE s.downloadStatus = 'FAILED'
          AND s.retryCount < :maxRetries
        """)
    int resetFailedSongsForRetry(@Param("maxRetries") int maxRetries);

    /** Retrieve songs in PENDING state ordered by creation time (FIFO). */
    List<Song> findByDownloadStatusOrderByCreatedAtAsc(DownloadStatus status);
}
