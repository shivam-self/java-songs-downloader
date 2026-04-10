package com.bollywood.songsdownloader.util;

import com.bollywood.songsdownloader.model.DownloadStatus;
import com.bollywood.songsdownloader.model.Song;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts song metadata from a parsed HTML {@link Document}.
 *
 * <p>Two strategies are employed:</p>
 * <ol>
 *   <li><b>Structured extraction</b> — looks for common HTML patterns used by
 *       music sites (e.g. {@code <div class="song-item">}, {@code <li data-song>})</li>
 *   <li><b>Heuristic extraction</b> — scans all anchor tags for {@code .mp3} links
 *       and derives metadata from surrounding text / page context</li>
 * </ol>
 */
@Component
@Slf4j
public class SongParser {

    private static final Pattern MP3_LINK = Pattern.compile(
            "https?://[^\"'\\s]+\\.mp3(\\?[^\"'\\s]*)?", Pattern.CASE_INSENSITIVE);

    private static final Pattern YEAR_PATTERN = Pattern.compile("\\b(19[5-9]\\d|20[0-2]\\d)\\b");

    /**
     * Extracts all songs discoverable from the given document.
     *
     * @param doc      Jsoup-parsed HTML document
     * @param pageUrl  absolute URL of the page (used as sourceUrl fallback)
     * @return list of {@link Song} entities (not yet persisted)
     */
    public List<Song> extractSongs(Document doc, String pageUrl) {
        List<Song> songs = new ArrayList<>();

        // Strategy 1: structured extraction via common song-listing selectors
        songs.addAll(extractStructured(doc, pageUrl));

        // Strategy 2: heuristic MP3 link scan (catches what strategy 1 misses)
        if (songs.isEmpty()) {
            songs.addAll(extractHeuristic(doc, pageUrl));
        }

        log.debug("Extracted {} songs from {}", songs.size(), pageUrl);
        return songs;
    }

    // ── Structured Extraction ─────────────────────────────────────────────────

    private List<Song> extractStructured(Document doc, String pageUrl) {
        List<Song> result = new ArrayList<>();
        String movieName = extractMovieName(doc);
        Integer year = extractYear(doc.title());

        // Common song-list containers used by popular Bollywood music sites
        Elements songElements = doc.select(
                ".song-list li, .track-list tr, .songs-table tbody tr, " +
                "[data-song-id], .song-item, .audio-item");

        for (Element el : songElements) {
            String mp3Url = el.select("a[href$=.mp3]").attr("abs:href");
            if (mp3Url.isBlank()) continue;

            String title = cleanText(el.select(".song-title, .title, td:first-child").text());
            if (title.isBlank()) title = filenameFromUrl(mp3Url);

            String artist = cleanText(el.select(".singer, .artist, .singer-name").text());
            String quality = el.hasAttr("data-quality") ? el.attr("data-quality") : "";

            result.add(buildSong(title, movieName, artist, year, quality, pageUrl, mp3Url));
        }
        return result;
    }

    // ── Heuristic Extraction ──────────────────────────────────────────────────

    private List<Song> extractHeuristic(Document doc, String pageUrl) {
        List<Song> result = new ArrayList<>();
        String movieName = extractMovieName(doc);
        Integer year = extractYear(doc.title());

        // Find all .mp3 links anywhere in the document
        for (Element a : doc.select("a[href]")) {
            String href = a.absUrl("href");
            if (!href.toLowerCase().endsWith(".mp3")) continue;

            String title = cleanText(a.text());
            if (title.isBlank()) title = filenameFromUrl(href);

            result.add(buildSong(title, movieName, "", year, "", pageUrl, href));
        }

        // Also scan raw HTML for .mp3 URLs embedded in JS / data attributes
        Matcher m = MP3_LINK.matcher(doc.html());
        while (m.find()) {
            String url = m.group();
            boolean alreadyCaptured = result.stream()
                    .anyMatch(s -> url.equals(s.getDownloadUrl()));
            if (!alreadyCaptured) {
                result.add(buildSong(filenameFromUrl(url), movieName, "", year, "", pageUrl, url));
            }
        }

        return result;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Song buildSong(String title, String movie, String artist,
                           Integer year, String quality, String sourceUrl, String downloadUrl) {
        return Song.builder()
                .title(title)
                .movieName(movie)
                .artist(artist)
                .albumYear(year)
                .quality(quality.isBlank() ? "128kbps" : quality)
                .sourceUrl(sourceUrl)
                .downloadUrl(downloadUrl)
                .downloadStatus(DownloadStatus.PENDING)
                .build();
    }

    private String extractMovieName(Document doc) {
        String title = doc.title();
        // Common patterns: "Songs of <Movie> (Year)" or "<Movie> MP3 Songs"
        title = title.replaceAll("(?i)\\bsong(s)?\\b.*", "").trim();
        title = title.replaceAll("(?i)\\bmp3\\b.*", "").trim();
        title = title.replaceAll("\\(\\d{4}\\)", "").trim();
        return cleanText(title.isBlank() ? "Unknown" : title);
    }

    private Integer extractYear(String text) {
        if (text == null) return null;
        Matcher m = YEAR_PATTERN.matcher(text);
        return m.find() ? Integer.parseInt(m.group()) : null;
    }

    private String filenameFromUrl(String url) {
        try {
            String path = url.split("\\?")[0];
            String filename = path.substring(path.lastIndexOf('/') + 1);
            // Decode URL-encoded characters (e.g., %20 -> space)
            filename = java.net.URLDecoder.decode(filename, java.nio.charset.StandardCharsets.UTF_8);
            return filename.replace(".mp3", "").replace("-", " ").replace("_", " ").strip();
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private String cleanText(String text) {
        return text == null ? "" : text.strip();
    }
}
