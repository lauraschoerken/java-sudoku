package com.sudoku.api.dto;

import java.time.LocalDate;

public record CalendarDayResponse(
	LocalDate date,
	long completedGames,
	long pendingGames,
	boolean dailySudokuCompleted,
	boolean dailySudokuStarted
) {
}
