package com.sudoku.api.dto;

import com.sudoku.api.models.Difficulty;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PrintPackRequest(
	@Min(1) @Max(50) int quantity,
	@Min(2) @Max(4) int subgridSize,
	@NotNull Difficulty difficulty,
	boolean includeSolutions
) {
}
