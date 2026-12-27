package com.sudoku.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.NotBlank;

/** Se entra con el nombre de usuario o con el correo. */
public record AuthRequest(
	@NotBlank @JsonAlias({ "email", "username" }) String identifier,
	@NotBlank String password
) {
}
