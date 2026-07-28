package com.sudoku.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.GameStatus;
import com.sudoku.api.models.TimerMode;

public record GameSessionResponse(
	Long id,
	Long userId,
	Long puzzleId,
	int subgridSize,
	int gridSize,
	Difficulty difficulty,
	int[][] initialBoard,
	int[][] currentBoard,
	Map<String, Set<Integer>> notes,
	Set<String> errorCells,
	Set<String> hintedCells,
	GameStatus status,
	TimerMode timerMode,
	Integer countdownSeconds,
	Integer maxErrors,
	boolean errorWarningsEnabled,
	int mistakes,
	int hintsUsed,
	int elapsedSeconds,
	Instant startedAt,
	Instant finishedAt,
	boolean dailyGame,
	boolean started
) {
}
