package com.sudoku.api.dto;

import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.TimerMode;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateGameRequest(
	Long userId,
	@Min(2) @Max(4) int subgridSize,
	@NotNull Difficulty difficulty,
	@NotNull TimerMode timerMode,
	Integer countdownSeconds,
	Integer maxErrors,
	boolean errorWarningsEnabled
) {
}
