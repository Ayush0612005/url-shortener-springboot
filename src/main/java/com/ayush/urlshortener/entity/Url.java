package com.ayush.urlshortener.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "urls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Url {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String originalUrl;

    // Null only between the first insert, which gives the id, and the update that sets the code.
    // Binary collation, because Base62 codes are case-sensitive and MySQL ignores case by default.
    @Column(unique = true, columnDefinition = "varchar(16) character set utf8mb4 collate utf8mb4_bin")
    private String shortCode;

    @Builder.Default
    @Column(nullable = false)
    private Long clickCount = 0L;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime expiresAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column
    private LocalDateTime lastAccessedAt;


}
