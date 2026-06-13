package com.sudoku.api.dto;

public record HintResponse(
	GameSessionResponse game,
	int rowIndex,
	int colIndex,
	int value
) {
}
