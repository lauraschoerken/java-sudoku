package com.sudoku.api.repositories;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.GameStatus;

public interface GameSessionRepository extends JpaRepository<GameSession, Long> {
	@EntityGraph(attributePaths = { "puzzle", "user" })
	Optional<GameSession> findWithPuzzleAndUserById(Long id);

	@EntityGraph(attributePaths = { "puzzle", "user" })
	List<GameSession> findByUserIdAndStartedTrueOrderByStartedAtDesc(Long userId);

	@EntityGraph(attributePaths = { "puzzle", "user" })
	Optional<GameSession> findFirstByUserIdAndDailyGameFalseAndStatusInOrderByStartedAtDesc(Long userId, List<GameStatus> statuses);

	@EntityGraph(attributePaths = { "puzzle", "user" })
	List<GameSession> findByUserIdAndStartedTrueAndStartedAtBetweenOrderByStartedAtAsc(
		Long userId,
		Instant start,
		Instant end
	);
}
