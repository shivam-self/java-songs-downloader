package com.bollywood.songsdownloader.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Strongly-typed configuration properties for the downloader.
 * All values are bound from the {@code downloader.*} namespace in
 * {@code application.properties}.
 */
@Configuration
@ConfigurationProperties(prefix = "downloader")
@Validated
@Data
public class AppProperties {

    /** Directory where downloaded MP3 files are saved. */
    @NotBlank
    private String outputDirectory = "downloads";

    /** Maximum number of retry attempts for failed downloads. */
    @Min(0)
    private int maxRetries = 3;

    /** Delay in milliseconds between retry attempts. */
    @Min(0)
    private long retryDelayMs = 2000;

    /** Number of seconds to wait for an HTTP response body. */
    @Min(1)
    private int requestTimeoutSeconds = 30;

    /** User-Agent header sent with all HTTP requests. */
    @NotNull
    private String userAgent = "Mozilla/5.0 (BollywoodSongsBot/1.0)";

    /** Whether to skip songs that have already been downloaded. */
    private boolean skipExisting = true;

    /** Preferred audio quality (e.g., "320kbps", "128kbps"). */
    private String preferredQuality = "320kbps";

    /**
     * Crawl settings nested block.
     * Includes depth limits and politeness delays.
     */
    @NotNull
    private Crawl crawl = new Crawl();

    @Data
    public static class Crawl {
        /** Maximum crawl depth from the starting URL (BFS levels). */
        @Min(1)
        private int maxDepth = 3;

        /** Maximum number of pages to crawl per single session. */
        @Min(1)
        private int maxPages = 200;

        /**
         * Milliseconds of polite delay between requests to the same host.
         * Helps avoid being blocked as a bot.
         */
        @Min(0)
        private long politenessDelayMs = 300;
    }
}
