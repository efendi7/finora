package com.finora.gamification;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Entity untuk tabel user_streaks.
 * 1 row per user (UNIQUE user_id).
 * Tidak ada created_at/updated_at — sesuai DATABASE.md bagian 3.
 */
@Entity
@Table(name = "user_streaks")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class UserStreak {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "current_streak", nullable = false)
    private int currentStreak;

    @Column(name = "longest_streak", nullable = false)
    private int longestStreak;

    @Column(name = "last_logged_date")
    private LocalDate lastLoggedDate;
}
