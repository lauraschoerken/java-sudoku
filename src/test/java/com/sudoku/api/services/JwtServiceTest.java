package com.sudoku.api.services;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.sudoku.api.config.JwtProperties;
import com.sudoku.api.models.User;

class JwtServiceTest {

	@Test
	void createsAndReadsSignedTokenSubject() {
		JwtProperties properties = new JwtProperties();
		properties.setSecret("test-secret-test-secret-test-secret-test-secret");
		properties.setExpirationMinutes(15);
		JwtService service = new JwtService(properties);
		User user = new User();
		user.setId(1L);
		user.setEmail("laura@example.com");
		user.setUsername("laura");

		String token = service.createToken(user);

		assertThat(service.getSubject(token)).isEqualTo("laura@example.com");
	}
}
