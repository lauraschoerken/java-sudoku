package com.sudoku.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
	@NotBlank @Size(max = 50) String username,
	@NotBlank @Email @Size(max = 120) String email,
	@Size(max = 16) String avatar
) {
}
