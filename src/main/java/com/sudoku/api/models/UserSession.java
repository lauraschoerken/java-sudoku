package com.sudoku.api.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Sesion abierta en un dispositivo. Borrarla la cierra al momento. */
@Entity
@Table(name = "user_session", indexes = @Index(name = "ix_user_session_user", columnList = "user_id"))
public class UserSession {

	@Id
	@Column(length = 64)
	private String id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(length = 300)
	private String userAgent;

	@Column(nullable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant lastSeenAt;

	@Column(nullable = false)
	private Instant expiresAt;

	protected UserSession() {
	}

	public UserSession(String id, User user, String userAgent, Instant createdAt, Instant expiresAt) {
		this.id = id;
		this.user = user;
		this.userAgent = userAgent;
		this.createdAt = createdAt;
		this.lastSeenAt = createdAt;
		this.expiresAt = expiresAt;
	}

	public String getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getUserAgent() {
		return userAgent;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getLastSeenAt() {
		return lastSeenAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}
}
