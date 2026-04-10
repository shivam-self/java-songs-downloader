package com.bollywood.songsdownloader.service;

import com.bollywood.songsdownloader.config.AppProperties;
import com.bollywood.songsdownloader.model.DownloadStatus;
import com.bollywood.songsdownloader.model.Song;
import com.bollywood.songsdownloader.repository.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Orchestration service that manages the download queue.
 *
 * <p>Periodically scans for PENDING songs and dispatches them to
 * {@link DownloadService}. Also provides manual retry for FAILED songs.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DownloadQueueService {

    private final SongRepository songRepository;
    private final DownloadService downloadService;
    private final AppProperties appProperties;

    /**
     * Every 30 seconds, pick up any PENDING songs and dispatch them.
     */
    @Scheduled(fixedDelayString = "${downloader.queue.poll-interval-ms:30000}")
    @Transactional
    public void processPendingQueue() {
        List<Song> pending = songRepository
                .findByDownloadStatusOrderByCreatedAtAsc(DownloadStatus.PENDING);

        if (pending.isEmpty()) return;
        log.info("Queue poll: dispatching {} pending songs", pending.size());

        pending.forEach(song -> {
            song.setDownloadStatus(DownloadStatus.QUEUED);
            songRepository.save(song);
            downloadService.downloadSong(song);
        });
    }

    /**
     * Manually retry all FAILED songs that haven't exceeded the max retry count.
     *
     * @return number of songs reset for retry
     */
    @Transactional
    public int retryFailedSongs() {
        int resetCount = songRepository.resetFailedSongsForRetry(appProperties.getMaxRetries());
        log.info("Retrying {} failed songs", resetCount);

        List<Song> retryQueue = songRepository
                .findByDownloadStatusOrderByCreatedAtAsc(DownloadStatus.PENDING);
        retryQueue.forEach(downloadService::downloadSong);

        return resetCount;
    }

    /**
     * Returns a snapshot of the current queue statistics.
     */
    public QueueStats getQueueStats() {
        return new QueueStats(
                songRepository.countByDownloadStatus(DownloadStatus.PENDING),
                songRepository.countByDownloadStatus(DownloadStatus.QUEUED),
                songRepository.countByDownloadStatus(DownloadStatus.IN_PROGRESS),
                songRepository.countByDownloadStatus(DownloadStatus.COMPLETED),
                songRepository.countByDownloadStatus(DownloadStatus.FAILED),
                songRepository.countByDownloadStatus(DownloadStatus.CANCELLED)
        );
    }

    /** Immutable queue status snapshot returned to API callers. */
    public record QueueStats(long pending, long queued, long inProgress,
                             long completed, long failed, long cancelled) {}
}
