package com.sudoku.api.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.GameMove;

public interface GameMoveRepository extends JpaRepository<GameMove, Long> {
	void deleteAllByGameSessionId(Long gameSessionId);
}
