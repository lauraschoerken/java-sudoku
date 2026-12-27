package com.sudoku.api.services;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.config.JwtProperties;
import com.sudoku.api.models.User;
import com.sudoku.api.models.UserSession;
import com.sudoku.api.repositories.UserSessionRepository;

/** Sesiones largas que se pueden cerrar una a una. El token solo vale mientras exista la suya. */
@Service
public class SessionService {

	private static final Duration TOUCH_EVERY = Duration.ofMinutes(5);
	private static final int MAX_USER_AGENT = 300;

	private final SecureRandom random = new SecureRandom();
	private final UserSessionRepository sessionRepository;
	private final JwtService jwtService;
	private final JwtProperties properties;

	public SessionService(UserSessionRepository sessionRepository, JwtService jwtService, JwtProperties properties) {
		this.sessionRepository = sessionRepository;
		this.jwtService = jwtService;
		this.properties = properties;
	}

	@Transactional
	public UserSession open(User user, String userAgent) {
		Instant now = Instant.now();
		sessionRepository.deleteExpired(now);
		byte[] id = new byte[32];
		random.nextBytes(id);
		String device = userAgent == null || userAgent.length() <= MAX_USER_AGENT
			? userAgent
			: userAgent.substring(0, MAX_USER_AGENT);
		return sessionRepository.save(new UserSession(
			Base64.getUrlEncoder().withoutPadding().encodeToString(id),
			user,
			device,
			now,
			now.plus(Duration.ofMinutes(properties.getExpirationMinutes()))
		));
	}

	/** Devuelve la sesion del token si sigue abierta, y anota que se ha usado. */
	@Transactional
	public Optional<UserSession> resolve(String token) {
		var claims = jwtService.read(token);
		if (claims == null) return Optional.empty();
		Instant now = Instant.now();
		var session = sessionRepository.findByIdAndExpiresAtAfter(claims.sessionId(), now)
			.filter(found -> found.getUser().getId().equals(claims.userId()));
		session
			.filter(found -> found.getLastSeenAt().isBefore(now.minus(TOUCH_EVERY)))
			.ifPresent(found -> sessionRepository.touch(found.getId(), now));
		return session;
	}

	@Transactional(readOnly = true)
	public UserSession getRequired(String sessionId) {
		return sessionRepository.findByIdAndExpiresAtAfter(sessionId, Instant.now()).orElseThrow();
	}

	@Transactional(readOnly = true)
	public List<UserSession> list(Long userId) {
		return sessionRepository.findByUserIdAndExpiresAtAfterOrderByLastSeenAtDesc(userId, Instant.now());
	}

	@Transactional
	public boolean close(Long userId, String sessionId) {
		return sessionRepository.close(sessionId, userId) > 0;
	}

	@Transactional
	public int closeOthers(Long userId, String keepId) {
		return sessionRepository.closeOthers(userId, keepId);
	}

	@Transactional
	public void closeAll(Long userId) {
		sessionRepository.closeAll(userId);
	}
}
