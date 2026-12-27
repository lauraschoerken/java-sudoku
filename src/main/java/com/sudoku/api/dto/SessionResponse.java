package com.sudoku.api.dto;

import java.time.Instant;

public record SessionResponse(
	String id,
	String userAgent,
	Instant createdAt,
	Instant lastSeenAt,
	Instant expiresAt,
	boolean current
) {
}
