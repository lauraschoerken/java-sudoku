package com.sudoku.api.dto;

import java.util.Map;

public record UserStatsResponse(
	long playedGames,
	long wonGames,
	long lostGames,
	int bestTimeSeconds,
	int worstTimeSeconds,
	double averageTimeSeconds,
	int totalMistakes,
	int totalHints,
	Map<String, StatsBreakdownResponse> byDifficulty,
	Map<String, StatsBreakdownResponse> byGridSize
) {
}
