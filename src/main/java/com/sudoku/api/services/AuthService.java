package com.sudoku.api.services;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sudoku.api.dto.AuthRequest;
import com.sudoku.api.dto.AuthResponse;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.models.User;
import com.sudoku.api.models.UserSession;

@Service
public class AuthService {

	private final UserService userService;
	private final SessionService sessionService;
	private final AttemptLimiter attemptLimiter;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final SudokuMapper mapper;
	/** Se compara cuando la cuenta no existe, para tardar lo mismo. */
	private final String unknownUserHash;

	public AuthService(
		UserService userService,
		SessionService sessionService,
		AttemptLimiter attemptLimiter,
		PasswordEncoder passwordEncoder,
		JwtService jwtService,
		SudokuMapper mapper
	) {
		this.userService = userService;
		this.sessionService = sessionService;
		this.attemptLimiter = attemptLimiter;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.mapper = mapper;
		this.unknownUserHash = passwordEncoder.encode("unknown");
	}

	/** Solo crea la primera cuenta, que administra. Las demas las crea ella. */
	@Transactional
	public AuthResponse register(UserRequest request, String userAgent, String address) {
		String account = "register " + address;
		attemptLimiter.check(account, address);
		attemptLimiter.fail(account, address);
		if (!userService.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accounts are created by an administrator");
		}
		var user = userService.create(request);
		return respond(user, sessionService.open(user, userAgent));
	}

	@Transactional
	public AuthResponse login(AuthRequest request, String userAgent, String address) {
		String account = request.identifier().trim().toLowerCase(Locale.ROOT);
		attemptLimiter.check(account, address);
		var user = userService.findByIdentifier(account).orElse(null);
		boolean valid = passwordEncoder.matches(request.password(), user == null ? unknownUserHash : user.getPasswordHash());
		if (user == null || !valid) {
			attemptLimiter.fail(account, address);
			throw new BadCredentialsException("Invalid credentials");
		}
		attemptLimiter.succeed(account);
		return respond(user, sessionService.open(user, userAgent));
	}

	/** Tras editar el perfil: misma sesion, datos nuevos. */
	@Transactional(readOnly = true)
	public AuthResponse refresh(User user, String sessionId) {
		return respond(user, sessionService.getRequired(sessionId));
	}

	private AuthResponse respond(User user, UserSession session) {
		return new AuthResponse(jwtService.createToken(session), mapper.toUserResponse(user));
	}
}
