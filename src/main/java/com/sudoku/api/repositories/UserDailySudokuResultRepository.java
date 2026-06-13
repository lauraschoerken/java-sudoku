package com.sudoku.api.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.UserDailySudokuResult;

public interface UserDailySudokuResultRepository extends JpaRepository<UserDailySudokuResult, Long> {
	@EntityGraph(attributePaths = { "gameSession", "gameSession.puzzle", "gameSession.user", "gameResult", "dailySudoku", "user" })
	Optional<UserDailySudokuResult> findByUserIdAndDailySudokuId(Long userId, Long dailySudokuId);

	@EntityGraph(attributePaths = { "gameSession", "gameSession.puzzle", "gameSession.user", "gameResult", "dailySudoku", "user" })
	Optional<UserDailySudokuResult> findByGameSessionId(Long gameSessionId);
}
