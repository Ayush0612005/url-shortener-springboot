package com.ayush.urlshortener.repository;

import com.ayush.urlshortener.entity.Url;
import com.ayush.urlshortener.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortCode(String shortCode);

    List<Url> findByUser(User user);

    boolean existsByShortCode(String shortCode);

    // One UPDATE, so parallel clicks are not lost. Returns 0 if the link is missing or expired.
    @Modifying
    @Transactional
    @Query("""
            update Url u
            set u.clickCount = u.clickCount + 1, u.lastAccessedAt = :now
            where u.shortCode = :shortCode
              and (u.expiresAt is null or u.expiresAt > :now)
            """)
    int recordClick(@Param("shortCode") String shortCode, @Param("now") LocalDateTime now);
}
