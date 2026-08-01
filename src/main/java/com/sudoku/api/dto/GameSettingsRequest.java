package com.sudoku.api.dto;

import com.sudoku.api.models.TimerMode;

public record GameSettingsRequest(
	TimerMode timerMode,
	Integer countdownSeconds,
	Integer maxErrors,
	Boolean errorWarningsEnabled
) {
}
