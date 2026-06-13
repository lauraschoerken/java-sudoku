package com.sudoku.api.services;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.sudoku.api.models.Difficulty;

class SudokuGeneratorServiceTest {

	private final SudokuGeneratorService service = new SudokuGeneratorService();

	@Test
	void generatesValidSolutionsForSupportedSizes() {
		for (int subgridSize : new int[] { 2, 3, 4 }) {
			var puzzle = service.generate(subgridSize, Difficulty.MEDIUM);

			assertThat(puzzle.getGridSize()).isEqualTo(subgridSize * subgridSize);
			assertThat(service.isValidSolution(puzzle.getSolutionBoard(), subgridSize)).isTrue();
		}
	}

	@Test
	void hidesCellsAccordingToDifficulty() {
		var easy = service.generate(3, Difficulty.EASY);
		var expert = service.generate(3, Difficulty.EXPERT);

		assertThat(countHidden(expert.getInitialBoard())).isGreaterThan(countHidden(easy.getInitialBoard()));
	}

	private int countHidden(int[][] board) {
		int hidden = 0;
		for (int[] row : board) {
			for (int value : row) {
				if (value == 0) hidden++;
			}
		}
		return hidden;
	}
}
