package com.sudoku.api.dto;

import com.sudoku.api.models.Difficulty;

public record SudokuPuzzleResponse(
	Long id,
	int subgridSize,
	int gridSize,
	Difficulty difficulty,
	int[][] puzzle,
	int[][] solution
) {
}
