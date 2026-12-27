package com.sudoku.api.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.sudoku.api.config.JwtProperties;
import com.sudoku.api.models.User;
import com.sudoku.api.models.UserSession;

class JwtServiceTest {

	@Test
	void createsAndReadsSignedToken() {
		JwtService service = new JwtService(secret("test-secret-test-secret-test-secret-test-secret"));

		var claims = service.read(service.createToken(session(Duration.ofMinutes(15))));

		assertThat(claims.userId()).isEqualTo(1L);
		assertThat(claims.sessionId()).isEqualTo("sesion");
	}

	@Test
	void rejectsExpiredAndTamperedTokens() {
		JwtService service = new JwtService(secret("test-secret-test-secret-test-secret-test-secret"));
		JwtService other = new JwtService(secret("other-secret-other-secret-other-secret-other"));

		assertThat(service.read(service.createToken(session(Duration.ofMinutes(-1))))).isNull();
		assertThat(service.read(other.createToken(session(Duration.ofMinutes(15))))).isNull();
		assertThat(service.read("a.b.c")).isNull();
	}

	@Test
	void refusesToStartWithoutAPrivateSecret() {
		for (String value : new String[] { null, "", "corto", "dev-only-change-this-secret-dev-only-change-this-secret" }) {
			assertThatThrownBy(() -> new JwtService(secret(value))).isInstanceOf(IllegalStateException.class);
		}
	}

	private JwtProperties secret(String value) {
		JwtProperties properties = new JwtProperties();
		properties.setSecret(value);
		return properties;
	}

	private UserSession session(Duration duration) {
		User user = new User();
		user.setId(1L);
		Instant now = Instant.now();
		return new UserSession("sesion", user, null, now, now.plus(duration));
	}
}
