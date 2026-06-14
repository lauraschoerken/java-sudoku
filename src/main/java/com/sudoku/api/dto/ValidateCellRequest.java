package com.sudoku.api.dto;

import jakarta.validation.constraints.Min;

public record ValidateCellRequest(
	@Min(0) int rowIndex,
	@Min(0) int colIndex,
	@Min(1) int value
) {
}
