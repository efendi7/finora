package com.finora.gamification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

import java.util.Optional;
import java.util.UUID;

public interface UserStreakRepository extends JpaRepository<UserStreak, UUID> {
    Optional<UserStreak> findByUserId(UUID userId);
}
