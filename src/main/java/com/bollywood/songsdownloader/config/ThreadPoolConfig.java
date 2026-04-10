package com.bollywood.songsdownloader.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Thread pool configuration for the multithreaded download engine.
 *
 * <p>Two separate pools are configured:</p>
 * <ul>
 *   <li><b>crawlExecutor</b> — lightweight pool for crawling/parsing HTML pages</li>
 *   <li><b>downloadExecutor</b> — heavier pool for streaming binary file downloads</li>
 * </ul>
 *
 * <p>All values are externalized to {@code application.properties} and can be
 * tuned per environment without recompilation.</p>
 */
@Configuration
public class ThreadPoolConfig {

    @Value("${downloader.crawl.pool.core-size:10}")
    private int crawlCoreSize;

    @Value("${downloader.crawl.pool.max-size:20}")
    private int crawlMaxSize;

    @Value("${downloader.crawl.pool.queue-capacity:500}")
    private int crawlQueueCapacity;

    @Value("${downloader.download.pool.core-size:20}")
    private int downloadCoreSize;

    @Value("${downloader.download.pool.max-size:50}")
    private int downloadMaxSize;

    @Value("${downloader.download.pool.queue-capacity:1000}")
    private int downloadQueueCapacity;

    /**
     * Executor used for crawling target pages and extracting song metadata.
     */
    @Bean(name = "crawlExecutor")
    public Executor crawlExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(crawlCoreSize);
        executor.setMaxPoolSize(crawlMaxSize);
        executor.setQueueCapacity(crawlQueueCapacity);
        executor.setThreadNamePrefix("crawl-worker-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    /**
     * Executor used for downloading song files using Java HttpClient.
     */
    @Bean(name = "downloadExecutor")
    public Executor downloadExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(downloadCoreSize);
        executor.setMaxPoolSize(downloadMaxSize);
        executor.setQueueCapacity(downloadQueueCapacity);
        executor.setThreadNamePrefix("download-worker-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
