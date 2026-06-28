package com.sudoku.api.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.GameResult;

public interface GameResultRepository extends JpaRepository<GameResult, Long> {
	List<GameResult> findByUserIdOrderByElapsedSecondsAsc(Long userId);

	List<GameResult> findByUserIdOrderByElapsedSecondsDesc(Long userId);

	Optional<GameResult> findByGameSessionId(Long gameSessionId);

	void deleteByGameSessionId(Long gameSessionId);
}
