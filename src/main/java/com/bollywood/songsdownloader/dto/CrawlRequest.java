package com.bollywood.songsdownloader.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/** Request body for initiating a crawl session. */
@Data
public class CrawlRequest {

    @NotBlank(message = "Seed URL must not be blank")
    @Pattern(regexp = "https?://.*", message = "Seed URL must start with http:// or https://")
    private String seedUrl;
}
