package com.sudoku.api.dto;

import java.util.Set;

import jakarta.validation.constraints.Min;

public record NotesUpdateRequest(
	@Min(0) int rowIndex,
	@Min(0) int colIndex,
	Set<Integer> notes
) {
}
