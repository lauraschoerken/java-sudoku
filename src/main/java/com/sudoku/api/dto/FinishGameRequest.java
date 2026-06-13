package com.sudoku.api.dto;

import com.sudoku.api.models.GameStatus;

public record FinishGameRequest(
	GameStatus status,
	Integer elapsedSeconds
) {
}
