package com.sudoku.api.dto;

import com.sudoku.api.models.Difficulty;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GenerateSudokuRequest(
	@Min(2) @Max(4) int subgridSize,
	@NotNull Difficulty difficulty
) {
}
