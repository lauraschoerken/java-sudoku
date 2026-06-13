package com.sudoku.api.dto;

public record AuthResponse(
	String token,
	UserResponse user
) {
}
