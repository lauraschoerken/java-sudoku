package com.sudoku.api.dto;

public record StatsBreakdownResponse(
	long playedGames,
	long wonGames,
	long lostGames,
	int bestTimeSeconds,
	double averageTimeSeconds,
	int totalMistakes,
	int totalHints
) {
}
