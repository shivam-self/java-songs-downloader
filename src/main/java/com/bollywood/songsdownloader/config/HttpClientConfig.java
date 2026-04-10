package com.bollywood.songsdownloader.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Configures the shared {@link HttpClient} used by the download engine.
 *
 * <p>A single {@code HttpClient} instance is shared across all download threads.
 * Java's {@code HttpClient} is thread-safe and designed for concurrent use,
 * maintaining a connection pool internally to avoid TCP handshake overhead
 * on repeated requests to the same host.</p>
 *
 * <p>Key settings:</p>
 * <ul>
 *   <li>HTTP/2 preferred with HTTP/1.1 fallback</li>
 *   <li>Configurable connection and request timeouts</li>
 *   <li>Follow redirects automatically (NORMAL policy)</li>
 * </ul>
 */
@Configuration
public class HttpClientConfig {

    @Value("${downloader.http.connect-timeout-seconds:10}")
    private int connectTimeoutSeconds;

    @Bean
    public HttpClient httpClient() {
        CookieManager cookieManager = new CookieManager();
        cookieManager.setCookiePolicy(CookiePolicy.ACCEPT_ORIGINAL_SERVER);

        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(connectTimeoutSeconds))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .cookieHandler(cookieManager)
                .build();
    }
}
