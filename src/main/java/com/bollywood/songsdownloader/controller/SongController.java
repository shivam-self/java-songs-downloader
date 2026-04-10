package com.bollywood.songsdownloader.controller;

import com.bollywood.songsdownloader.dto.SongResponse;
import com.bollywood.songsdownloader.model.DownloadStatus;
import com.bollywood.songsdownloader.model.Song;
import com.bollywood.songsdownloader.repository.SongRepository;
import com.bollywood.songsdownloader.service.DownloadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST controller exposing song metadata and per-song download triggers.
 */
@RestController
@RequestMapping("/api/v1/songs")
@RequiredArgsConstructor
@Tag(name = "Songs", description = "Query song metadata and trigger individual downloads")
public class SongController {

    private final SongRepository songRepository;
    private final DownloadService downloadService;

    @GetMapping
    @Operation(summary = "List all songs (paginated)")
    public Page<SongResponse> listSongs(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return songRepository.findAll(pageable).map(this::toResponse);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a song by ID")
    public SongResponse getSong(@PathVariable Long id) {
        return songRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Song not found: " + id));
    }

    @GetMapping("/by-movie")
    @Operation(summary = "Find songs by movie name")
    public List<SongResponse> byMovie(
            @Parameter(description = "Movie name (case-insensitive)")
            @RequestParam String movie) {
        return songRepository.findByMovieNameIgnoreCase(movie)
                .stream().map(this::toResponse).toList();
    }

    @GetMapping("/by-status")
    @Operation(summary = "Filter songs by download status")
    public List<SongResponse> byStatus(@RequestParam DownloadStatus status) {
        return songRepository.findByDownloadStatus(status)
                .stream().map(this::toResponse).toList();
    }

    @PostMapping("/{id}/download")
    @Operation(summary = "Re-trigger download for a specific song")
    public ResponseEntity<SongResponse> triggerDownload(@PathVariable Long id) {
        Song song = songRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Song not found: " + id));

        song.setDownloadStatus(DownloadStatus.PENDING);
        songRepository.save(song);
        downloadService.downloadSong(song);

        return ResponseEntity.accepted().body(toResponse(song));
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private SongResponse toResponse(Song s) {
        return SongResponse.builder()
                .id(s.getId())
                .title(s.getTitle())
                .movieName(s.getMovieName())
                .artist(s.getArtist())
                .musicDirector(s.getMusicDirector())
                .albumYear(s.getAlbumYear())
                .quality(s.getQuality())
                .language(s.getLanguage())
                .fileSizeBytes(s.getFileSizeBytes())
                .downloadStatus(s.getDownloadStatus())
                .retryCount(s.getRetryCount())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
