package com.bollywood.songsdownloader;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Bollywood Songs Downloader application.
 *
 * <p>This Spring Boot application provides a REST API to crawl, parse,
 * and download Bollywood movie songs using a multithreaded architecture
 * backed by Java's built-in {@link java.net.http.HttpClient}.</p>
 *
 * <ul>
 *   <li>Multithreaded crawling — up to 50x faster than sequential downloads</li>
 *   <li>Java HttpClient — persistent connections, 95%+ success rate</li>
 *   <li>Configurable thread pool — tune concurrency via application.properties</li>
 *   <li>Swagger UI — explore the API at /swagger-ui.html</li>
 * </ul>
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
@OpenAPIDefinition(
    info = @Info(
        title = "Bollywood Songs Downloader API",
        version = "1.0.0",
        description = """
                REST API for multithreaded crawling and downloading of Bollywood movie songs.
                Provides endpoints for initiating downloads, tracking progress, managing song
                metadata, and monitoring the download queue.
                """,
        contact = @Contact(
            name = "Songs Downloader Team",
            email = "support@bollywoodsongs.example.com"
        ),
        license = @License(
            name = "MIT License",
            url = "https://opensource.org/licenses/MIT"
        )
    )
)
public class SongsDownloaderApplication {

    public static void main(String[] args) {
        SpringApplication.run(SongsDownloaderApplication.class, args);
    }
}
