package com.sudoku.api.dto;

public record UserStatsResponse(
	long playedGames,
	long wonGames,
	long lostGames,
	int bestTimeSeconds,
	int worstTimeSeconds,
	double averageTimeSeconds,
	int totalMistakes,
	int totalHints
) {
}
