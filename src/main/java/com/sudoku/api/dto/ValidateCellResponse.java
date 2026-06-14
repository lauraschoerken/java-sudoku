package com.sudoku.api.dto;

public record ValidateCellResponse(
	boolean correct,
	int expectedValue
) {
}
