package com.bollywood.songsdownloader.controller;

import com.bollywood.songsdownloader.dto.CrawlRequest;
import com.bollywood.songsdownloader.model.CrawlSession;
import com.bollywood.songsdownloader.service.CrawlService;
import com.bollywood.songsdownloader.service.DownloadQueueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for triggering crawl operations and managing the download queue.
 */
@RestController
@RequestMapping("/api/v1/crawl")
@RequiredArgsConstructor
@Tag(name = "Crawl", description = "Endpoints to start and monitor crawl sessions")
public class CrawlController {

    private final CrawlService crawlService;
    private final DownloadQueueService queueService;

    @PostMapping("/start")
    @Operation(
        summary = "Start a new crawl session",
        description = "Begins multithreaded BFS crawl from the provided seed URL. " +
                      "Returns immediately; crawl runs asynchronously in the background."
    )
    @ApiResponse(responseCode = "202", description = "Crawl initiated")
    public ResponseEntity<Map<String, String>> startCrawl(
            @Valid @RequestBody CrawlRequest request) {

        crawlService.crawl(request.getSeedUrl());
        return ResponseEntity.accepted()
                .body(Map.of(
                        "message", "Crawl started",
                        "seedUrl", request.getSeedUrl(),
                        "status", "ASYNC — check /api/v1/queue/stats for progress"
                ));
    }

    @GetMapping("/queue/stats")
    @Operation(summary = "Download queue statistics")
    public ResponseEntity<DownloadQueueService.QueueStats> getQueueStats() {
        return ResponseEntity.ok(queueService.getQueueStats());
    }

    @PostMapping("/retry-failed")
    @Operation(summary = "Retry all failed downloads within the max-retry threshold")
    public ResponseEntity<Map<String, Object>> retryFailed() {
        int count = queueService.retryFailedSongs();
        return ResponseEntity.ok(Map.of("retriedSongs", count));
    }
}
