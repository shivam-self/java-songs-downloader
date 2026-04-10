package com.bollywood.songsdownloader.service;

import com.bollywood.songsdownloader.config.AppProperties;
import com.bollywood.songsdownloader.model.Song;
import com.bollywood.songsdownloader.model.DownloadStatus;
import com.bollywood.songsdownloader.repository.SongRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous service responsible for downloading individual song files.
 *
 * <p>Each download runs on the {@code downloadExecutor} thread pool defined in
 * {@link com.bollywood.songsdownloader.config.ThreadPoolConfig}. The method
 * returns a {@link CompletableFuture} so the calling layer can compose multiple
 * downloads without blocking.</p>
 *
 * <p><b>Download flow per song:</b></p>
 * <ol>
 *   <li>Transition status → IN_PROGRESS</li>
 *   <li>Build HTTP GET request with timeout headers</li>
 *   <li>Stream response body to a temp file, then atomically move to output dir</li>
 *   <li>On success → COMPLETED; on failure → FAILED (with error saved)</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DownloadService {

    private final HttpClient httpClient;
    private final SongRepository songRepository;
    private final AppProperties appProperties;

    /**
     * Downloads a single song file asynchronously.
     *
     * @param song the song to download (must have a non-null {@code downloadUrl})
     * @return a future resolving to the updated {@link Song} entity
     */
    @Async("downloadExecutor")
    @Transactional
    public CompletableFuture<Song> downloadSong(Song song) {
        log.info("[{}] Starting download: {} - {}",
                Thread.currentThread().getName(), song.getMovieName(), song.getTitle());

        markInProgress(song);

        try {
            Path outputPath = resolveOutputPath(song);
            Files.createDirectories(outputPath.getParent());

            if (appProperties.isSkipExisting() && Files.exists(outputPath)) {
                log.info("Skipping already-downloaded song: {}", outputPath);
                return CompletableFuture.completedFuture(markCompleted(song, outputPath));
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(song.getDownloadUrl()))
                    .timeout(Duration.ofSeconds(appProperties.getRequestTimeoutSeconds()))
                    .header("User-Agent", appProperties.getUserAgent())
                    .header("Accept", "audio/mpeg, audio/*, */*")
                    .GET()
                    .build();

            HttpResponse<InputStream> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode() + " for: " + song.getDownloadUrl());
            }

            // Write to a temp file first; then atomic move (avoids partial files)
            Path tempFile = Files.createTempFile("song-", ".tmp");
            try {
                try (InputStream body = response.body()) {
                    Files.copy(body, tempFile, StandardCopyOption.REPLACE_EXISTING);
                }

                long fileSizeBytes = Files.size(tempFile);
                Files.move(tempFile, outputPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);

                song.setFileSizeBytes(fileSizeBytes);
                log.info("[{}] Completed: {} ({} bytes)", Thread.currentThread().getName(),
                        outputPath.getFileName(), fileSizeBytes);

                return CompletableFuture.completedFuture(markCompleted(song, outputPath));
            } finally {
                Files.deleteIfExists(tempFile);
            }

        } catch (Exception ex) {
            log.error("[{}] Failed downloading '{}' for movie '{}' (URL: {}): {}",
                    Thread.currentThread().getName(), song.getTitle(), song.getMovieName(),
                    song.getDownloadUrl(), ex.getMessage(), ex);
            return CompletableFuture.completedFuture(markFailed(song, ex.getMessage()));
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Song markInProgress(Song song) {
        song.setDownloadStatus(DownloadStatus.IN_PROGRESS);
        return songRepository.save(song);
    }

    private Song markCompleted(Song song, Path outputPath) {
        song.setDownloadStatus(DownloadStatus.COMPLETED);
        song.setLocalFilePath(outputPath.toAbsolutePath().toString());
        return songRepository.save(song);
    }

    private Song markFailed(Song song, String message) {
        song.setDownloadStatus(
                song.getRetryCount() < appProperties.getMaxRetries()
                        ? DownloadStatus.FAILED
                        : DownloadStatus.CANCELLED);
        song.setErrorMessage(message);
        return songRepository.save(song);
    }

    private Path resolveOutputPath(Song song) {
        String safeMovie = sanitize(song.getMovieName());
        String safeTitle = sanitize(song.getTitle()) + ".mp3";
        return Path.of(appProperties.getOutputDirectory(), safeMovie, safeTitle);
    }

    private static String sanitize(String name) {
        return name == null ? "Unknown"
                : name.replaceAll("[^a-zA-Z0-9\\s\\-_]", "").strip().replace(" ", "_");
    }
}
