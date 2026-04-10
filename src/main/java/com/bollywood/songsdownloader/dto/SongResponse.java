package com.bollywood.songsdownloader.dto;

import com.bollywood.songsdownloader.model.DownloadStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/** Response DTO returned by song-related API endpoints. */
@Data
@Builder
public class SongResponse {
    private Long id;
    private String title;
    private String movieName;
    private String artist;
    private String musicDirector;
    private Integer albumYear;
    private String quality;
    private String language;
    private Long fileSizeBytes;
    private DownloadStatus downloadStatus;
    private int retryCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
