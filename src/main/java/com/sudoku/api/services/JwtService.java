package com.sudoku.api.services;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudoku.api.config.JwtProperties;
import com.sudoku.api.models.User;

@Service
public class JwtService {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private final JwtProperties properties;

	public JwtService(JwtProperties properties) {
		this.properties = properties;
	}

	public String createToken(User user) {
		long expiresAt = Instant.now().plusSeconds(properties.getExpirationMinutes() * 60).getEpochSecond();
		String header = encodeJson("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
		String payload = encodeJson("""
			{"sub":"%s","userId":%d,"username":"%s","exp":%d}
			""".formatted(escape(user.getEmail()), user.getId(), escape(user.getUsername()), expiresAt));
		String unsigned = header + "." + payload;
		return unsigned + "." + sign(unsigned);
	}

	public String getSubject(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length != 3) return null;
			String unsigned = parts[0] + "." + parts[1];
			if (!constantTimeEquals(sign(unsigned), parts[2])) return null;
			JsonNode payload = MAPPER.readTree(Base64.getUrlDecoder().decode(parts[1]));
			if (payload.path("exp").asLong(0) < Instant.now().getEpochSecond()) return null;
			return payload.path("sub").asText(null);
		} catch (Exception e) {
			return null;
		}
	}

	private String encodeJson(String json) {
		return Base64.getUrlEncoder().withoutPadding()
			.encodeToString(json.getBytes(StandardCharsets.UTF_8));
	}

	private String sign(String unsignedToken) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(properties.getSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return Base64.getUrlEncoder().withoutPadding()
				.encodeToString(mac.doFinal(unsignedToken.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException("Could not sign JWT", e);
		}
	}

	private boolean constantTimeEquals(String a, String b) {
		if (a.length() != b.length()) return false;
		int result = 0;
		for (int i = 0; i < a.length(); i++) result |= a.charAt(i) ^ b.charAt(i);
		return result == 0;
	}

	private String escape(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
