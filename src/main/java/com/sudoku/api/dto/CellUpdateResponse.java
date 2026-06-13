package com.sudoku.api.dto;

public record CellUpdateResponse(
	GameSessionResponse game,
	boolean correct,
	boolean completed
) {
}
