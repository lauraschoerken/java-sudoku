package com.sudoku.api.dto;

import com.sudoku.api.models.TimerMode;

public record DailyGameSettingsRequest(
	TimerMode timerMode,
	Integer countdownSeconds,
	Integer maxErrors,
	Boolean errorWarningsEnabled
) {
}
