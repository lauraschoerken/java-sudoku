package com.sudoku.api.dto;

import java.time.LocalDate;
import com.sudoku.api.models.GameStatus;

public record CalendarDayResponse(
	LocalDate date,
	long completedGames,
	long pendingGames,
	boolean dailySudokuCompleted,
	boolean dailySudokuStarted,
	GameStatus dailySudokuStatus,
	int dailySudokuMistakes
) {
}
