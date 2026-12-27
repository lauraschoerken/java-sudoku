package com.sudoku.api.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudoku.api.config.JwtProperties;
import com.sudoku.api.models.UserSession;

@Service
public class JwtService {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final int MIN_SECRET_BYTES = 32;
	private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
	private final byte[] secret;

	public record Claims(Long userId, String sessionId) {
	}

	public JwtService(JwtProperties properties) {
		String value = properties.getSecret();
		if (value == null
			|| value.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES
			|| value.startsWith("dev-only-change-this-secret")) {
			throw new IllegalStateException("APP_JWT_SECRET must be set to a private value of at least 32 characters");
		}
		this.secret = value.getBytes(StandardCharsets.UTF_8);
	}

	public String createToken(UserSession session) {
		String payload = MAPPER.createObjectNode()
			.put("sub", String.valueOf(session.getUser().getId()))
			.put("sid", session.getId())
			.put("exp", session.getExpiresAt().getEpochSecond())
			.toString();
		String unsigned = encode(HEADER) + "." + encode(payload);
		return unsigned + "." + sign(unsigned);
	}

	/** Devuelve null si el token no es nuestro, ha caducado o no lleva sesion. */
	public Claims read(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length != 3) return null;
			String signature = sign(parts[0] + "." + parts[1]);
			if (!MessageDigest.isEqual(signature.getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
				return null;
			}
			JsonNode payload = MAPPER.readTree(Base64.getUrlDecoder().decode(parts[1]));
			if (payload.path("exp").asLong(0) < Instant.now().getEpochSecond()) return null;
			if (!payload.path("sid").isTextual()) return null;
			return new Claims(Long.valueOf(payload.path("sub").asText()), payload.path("sid").asText());
		} catch (Exception e) {
			return null;
		}
	}

	private String encode(String json) {
		return Base64.getUrlEncoder().withoutPadding()
			.encodeToString(json.getBytes(StandardCharsets.UTF_8));
	}

	private String sign(String unsignedToken) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret, "HmacSHA256"));
			return Base64.getUrlEncoder().withoutPadding()
				.encodeToString(mac.doFinal(unsignedToken.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException("Could not sign JWT", e);
		}
	}
}
