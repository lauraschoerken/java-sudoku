package com.sudoku.api.dto;

import jakarta.validation.constraints.Min;

public record CellUpdateRequest(
	@Min(0) int rowIndex,
	@Min(0) int colIndex,
	@Min(0) int value,
	Integer elapsedSeconds
) {
}
