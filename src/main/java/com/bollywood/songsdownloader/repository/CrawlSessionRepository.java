package com.bollywood.songsdownloader.repository;

import com.bollywood.songsdownloader.model.CrawlSession;
import com.bollywood.songsdownloader.model.CrawlStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** JPA repository for {@link CrawlSession} entities. */
@Repository
public interface CrawlSessionRepository extends JpaRepository<CrawlSession, Long> {

    List<CrawlSession> findByStatus(CrawlStatus status);

    List<CrawlSession> findTop10ByOrderByStartedAtDesc();
}
