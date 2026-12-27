package com.sudoku.api.dto;

public record UserResponse(Long id, String username, String email, String avatar, boolean admin) {
}
