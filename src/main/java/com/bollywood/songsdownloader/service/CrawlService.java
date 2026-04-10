package com.bollywood.songsdownloader.service;

import com.bollywood.songsdownloader.config.AppProperties;
import com.bollywood.songsdownloader.model.CrawlSession;
import com.bollywood.songsdownloader.model.CrawlStatus;
import com.bollywood.songsdownloader.model.DownloadStatus;
import com.bollywood.songsdownloader.model.Song;
import com.bollywood.songsdownloader.repository.CrawlSessionRepository;
import com.bollywood.songsdownloader.repository.SongRepository;
import com.bollywood.songsdownloader.util.SongParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Async service for crawling a seed URL and discovering song download links.
 *
 * <p>Uses BFS (Breadth-First Search) up to {@code maxDepth} pages, respecting
 * a configurable politeness delay between requests. Discovered songs are saved
 * directly to the database and then dispatched to {@link DownloadService}.</p>
 *
 * <p>Each crawl session is tracked in {@link CrawlSession} for reporting.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CrawlService {

    private final HttpClient httpClient;
    private final SongRepository songRepository;
    private final CrawlSessionRepository crawlSessionRepository;
    private final SongParser songParser;
    private final DownloadService downloadService;
    private final AppProperties appProperties;

    /**
     * Initiates an asynchronous crawl from the given seed URL.
     *
     * @param seedUrl starting URL for BFS crawl
     * @return CompletableFuture resolving to the completed {@link CrawlSession}
     */
    @Async("crawlExecutor")
    public CompletableFuture<CrawlSession> crawl(String seedUrl) {
        log.info("Starting crawl session from: {}", seedUrl);

        CrawlSession session = crawlSessionRepository.save(
                CrawlSession.builder().baseUrl(seedUrl).build());

        Set<String> visited = new HashSet<>();
        List<String> queue = new ArrayList<>();
        queue.add(seedUrl);

        int depth = 0;
        long start = System.currentTimeMillis();

        try {
            while (!queue.isEmpty() && depth < appProperties.getCrawl().getMaxDepth()
                    && session.getPagesCrawled() < appProperties.getCrawl().getMaxPages()) {

                List<String> nextQueue = new ArrayList<>();

                List<CompletableFuture<Void>> pageFutures = queue.stream()
                        .filter(url -> !visited.contains(url))
                        .map(url -> crawlPage(url, session, nextQueue, visited))
                        .toList();

                CompletableFuture.allOf(pageFutures.toArray(new CompletableFuture[0])).join();

                queue = nextQueue;
                depth++;
            }

            session.setStatus(CrawlStatus.COMPLETED);
            log.info("Crawl session {} finished: {} pages, {} songs found",
                    session.getId(), session.getPagesCrawled(), session.getSongsDiscovered());

        } catch (Exception ex) {
            session.setStatus(CrawlStatus.FAILED);
            session.setErrorMessage(ex.getMessage());
            log.error("Crawl session {} failed: {}", session.getId(), ex.getMessage(), ex);
        } finally {
            session.setDurationMs(System.currentTimeMillis() - start);
            session.setFinishedAt(LocalDateTime.now());
            crawlSessionRepository.save(session);
        }

        return CompletableFuture.completedFuture(session);
    }

    @Async("crawlExecutor")
    private CompletableFuture<Void> crawlPage(String url, CrawlSession session,
                                               List<String> nextQueue, Set<String> visited) {
        if (!visited.add(url)) return CompletableFuture.completedFuture(null);
        log.debug("[{}] Crawling: {}", Thread.currentThread().getName(), url);

        try {
            politeDelay();
            String html = fetchHtml(url);
            Document doc = Jsoup.parse(html, url);

            // Extract songs from this page
            List<Song> songs = songParser.extractSongs(doc, url);
            songs.stream()
                    .filter(s -> !songRepository.existsBySourceUrl(s.getSourceUrl()))
                    .forEach(song -> {
                        Song saved = songRepository.save(song);
                        session.setSongsDiscovered(session.getSongsDiscovered() + 1);
                        // Dispatch async download immediately
                        downloadService.downloadSong(saved)
                                .thenAccept(result -> {
                                    if (result.getDownloadStatus() == DownloadStatus.COMPLETED)
                                        session.setSongsDownloaded(session.getSongsDownloaded() + 1);
                                    else
                                        session.setSongsFailed(session.getSongsFailed() + 1);
                                });
                    });

            // Collect links for next BFS level
            doc.select("a[href]").stream()
                    .map(a -> a.absUrl("href"))
                    .filter(href -> !href.isBlank() && !visited.contains(href))
                    .limit(50)
                    .forEach(nextQueue::add);

            session.setPagesCrawled(session.getPagesCrawled() + 1);

        } catch (Exception ex) {
            log.warn("Failed to crawl page {}: {}", url, ex.getMessage());
        }

        return CompletableFuture.completedFuture(null);
    }

    private String fetchHtml(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(appProperties.getRequestTimeoutSeconds()))
                .header("User-Agent", appProperties.getUserAgent())
                .header("Accept", "text/html,application/xhtml+xml")
                .GET()
                .build();

        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400)
            throw new IOException("HTTP " + response.statusCode() + " for " + url);

        return response.body();
    }

    private void politeDelay() {
        long delay = appProperties.getCrawl().getPolitenessDelayMs();
        if (delay > 0) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                log.warn("Crawl thread Interrupted during polite delay");
                Thread.currentThread().interrupt();
            }
        }
    }
}
