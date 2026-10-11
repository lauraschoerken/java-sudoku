package com.sudoku.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

class WebConfigTest {

	@Test
	void acceptsConfiguredHttpsOriginForApiRequests() {
		var webConfig = new WebConfig();
		webConfig.setAllowedOrigins(java.util.List.of("https://sudoku.davidhormigafonso.work"));
		var source = (UrlBasedCorsConfigurationSource) webConfig.corsConfigurationSource();
		var request = new MockHttpServletRequest("OPTIONS", "/api/auth/me");

		var cors = source.getCorsConfiguration(request);

		assertThat(cors).isNotNull();
		assertThat(cors.getAllowedOrigins()).containsExactly("https://sudoku.davidhormigafonso.work");
		assertThat(cors.getAllowedMethods()).contains("OPTIONS", "PATCH");
	}
}
