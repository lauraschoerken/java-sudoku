package com.sudoku.api.dto;

import jakarta.validation.constraints.Size;

/** Lo que no se envia se queda como esta. */
public record UserAccessRequest(
	@Size(min = 1, max = 50) String username,
	String password
) {
}
