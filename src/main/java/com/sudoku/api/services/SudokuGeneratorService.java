package com.sudoku.api.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Service;

import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.SudokuPuzzle;

@Service
public class SudokuGeneratorService {

	private final Random random = new Random();

	public SudokuPuzzle generate(int subgridSize, Difficulty difficulty) {
		validateSubgridSize(subgridSize);
		int gridSize = subgridSize * subgridSize;
		int[][] solution = createEmptyBoard(gridSize);
		solve(solution, gridSize, subgridSize);
		int[][] puzzle = hideCells(solution, difficulty.getHiddenPercent());

		SudokuPuzzle sudokuPuzzle = new SudokuPuzzle();
		sudokuPuzzle.setSubgridSize(subgridSize);
		sudokuPuzzle.setGridSize(gridSize);
		sudokuPuzzle.setDifficulty(difficulty);
		sudokuPuzzle.setInitialBoard(puzzle);
		sudokuPuzzle.setSolutionBoard(solution);
		return sudokuPuzzle;
	}

	public boolean isValidSolution(int[][] board, int subgridSize) {
		validateSubgridSize(subgridSize);
		int size = subgridSize * subgridSize;
		if (board.length != size) return false;
		for (int i = 0; i < size; i++) {
			if (board[i].length != size) return false;
			if (!containsAllValues(row(board, i), size)) return false;
			if (!containsAllValues(column(board, i), size)) return false;
		}
		for (int row = 0; row < size; row += subgridSize) {
			for (int col = 0; col < size; col += subgridSize) {
				if (!containsAllValues(box(board, row, col, subgridSize), size)) return false;
			}
		}
		return true;
	}

	public int[][] copyBoard(int[][] board) {
		int[][] copy = new int[board.length][];
		for (int i = 0; i < board.length; i++) {
			copy[i] = board[i].clone();
		}
		return copy;
	}

	private void validateSubgridSize(int subgridSize) {
		if (subgridSize < 2 || subgridSize > 4) {
			throw new IllegalArgumentException("Subgrid size must be 2, 3 or 4");
		}
	}

	private int[][] createEmptyBoard(int size) {
		return new int[size][size];
	}

	private boolean solve(int[][] board, int size, int subgridSize) {
		int[] next = findEmpty(board, size);
		if (next == null) return true;
		List<Integer> candidates = candidates(size);
		Collections.shuffle(candidates, random);
		for (Integer candidate : candidates) {
			if (isSafe(board, next[0], next[1], candidate, size, subgridSize)) {
				board[next[0]][next[1]] = candidate;
				if (solve(board, size, subgridSize)) return true;
				board[next[0]][next[1]] = 0;
			}
		}
		return false;
	}

	private int[] findEmpty(int[][] board, int size) {
		for (int row = 0; row < size; row++) {
			for (int col = 0; col < size; col++) {
				if (board[row][col] == 0) return new int[] { row, col };
			}
		}
		return null;
	}

	private List<Integer> candidates(int size) {
		List<Integer> values = new ArrayList<>();
		for (int i = 1; i <= size; i++) values.add(i);
		return values;
	}

	private boolean isSafe(int[][] board, int row, int col, int value, int size, int subgridSize) {
		for (int i = 0; i < size; i++) {
			if (board[row][i] == value || board[i][col] == value) return false;
		}
		int startRow = row / subgridSize * subgridSize;
		int startCol = col / subgridSize * subgridSize;
		for (int r = 0; r < subgridSize; r++) {
			for (int c = 0; c < subgridSize; c++) {
				if (board[startRow + r][startCol + c] == value) return false;
			}
		}
		return true;
	}

	private int[][] hideCells(int[][] solution, int hiddenPercent) {
		int[][] puzzle = copyBoard(solution);
		int size = puzzle.length;
		int totalCells = size * size;
		int cellsToHide = (int) Math.floor(totalCells * Math.min(hiddenPercent, 95) / 100.0);
		List<Integer> positions = new ArrayList<>();
		for (int i = 0; i < totalCells; i++) positions.add(i);
		Collections.shuffle(positions, random);
		for (int i = 0; i < cellsToHide; i++) {
			int position = positions.get(i);
			puzzle[position / size][position % size] = 0;
		}
		return puzzle;
	}

	private int[] row(int[][] board, int row) {
		return board[row];
	}

	private int[] column(int[][] board, int col) {
		int[] values = new int[board.length];
		for (int row = 0; row < board.length; row++) values[row] = board[row][col];
		return values;
	}

	private int[] box(int[][] board, int startRow, int startCol, int subgridSize) {
		int[] values = new int[subgridSize * subgridSize];
		int index = 0;
		for (int r = 0; r < subgridSize; r++) {
			for (int c = 0; c < subgridSize; c++) {
				values[index++] = board[startRow + r][startCol + c];
			}
		}
		return values;
	}

	private boolean containsAllValues(int[] values, int size) {
		boolean[] seen = new boolean[size + 1];
		for (int value : values) {
			if (value < 1 || value > size || seen[value]) return false;
			seen[value] = true;
		}
		return true;
	}
}
