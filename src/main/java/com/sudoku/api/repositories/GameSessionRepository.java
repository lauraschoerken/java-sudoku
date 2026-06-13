package com.sudoku.api.repositories;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.GameSession;

public interface GameSessionRepository extends JpaRepository<GameSession, Long> {
	List<GameSession> findByUserIdOrderByStartedAtDesc(Long userId);

	List<GameSession> findByUserIdAndStartedAtBetweenOrderByStartedAtAsc(
		Long userId,
		Instant start,
		Instant end
	);
}
