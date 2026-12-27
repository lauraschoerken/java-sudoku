package com.sudoku.api.controllers;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.config.ClientAddress;
import com.sudoku.api.dto.AuthRequest;
import com.sudoku.api.dto.AuthResponse;
import com.sudoku.api.dto.ChangePasswordRequest;
import com.sudoku.api.dto.ClosedSessionsResponse;
import com.sudoku.api.dto.SessionResponse;
import com.sudoku.api.dto.UpdateProfileRequest;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.dto.UserResponse;
import com.sudoku.api.exceptions.NotFoundException;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.models.User;
import com.sudoku.api.services.AuthService;
import com.sudoku.api.services.SessionService;
import com.sudoku.api.services.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final UserService userService;
	private final SessionService sessionService;
	private final SudokuMapper mapper;

	public AuthController(
		AuthService authService,
		UserService userService,
		SessionService sessionService,
		SudokuMapper mapper
	) {
		this.authService = authService;
		this.userService = userService;
		this.sessionService = sessionService;
		this.mapper = mapper;
	}

	@PostMapping("/register")
	public AuthResponse register(@Valid @RequestBody UserRequest request, HttpServletRequest http) {
		return authService.register(request, http.getHeader(HttpHeaders.USER_AGENT), ClientAddress.of(http));
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody AuthRequest request, HttpServletRequest http) {
		return authService.login(request, http.getHeader(HttpHeaders.USER_AGENT), ClientAddress.of(http));
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(Authentication authentication) {
		sessionService.close(currentUser(authentication).getId(), sessionId(authentication));
	}

	@GetMapping("/sessions")
	public List<SessionResponse> sessions(Authentication authentication) {
		String current = sessionId(authentication);
		return sessionService.list(currentUser(authentication).getId()).stream()
			.map(session -> new SessionResponse(
				session.getId(),
				session.getUserAgent(),
				session.getCreatedAt(),
				session.getLastSeenAt(),
				session.getExpiresAt(),
				session.getId().equals(current)
			))
			.toList();
	}

	@DeleteMapping("/sessions")
	public ClosedSessionsResponse closeOtherSessions(Authentication authentication) {
		return new ClosedSessionsResponse(
			sessionService.closeOthers(currentUser(authentication).getId(), sessionId(authentication))
		);
	}

	@DeleteMapping("/sessions/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void closeSession(@PathVariable String id, Authentication authentication) {
		if (!sessionService.close(currentUser(authentication).getId(), id)) {
			throw new NotFoundException("Session not found");
		}
	}

	@GetMapping("/me")
	public UserResponse me(Authentication authentication) {
		return mapper.toUserResponse(currentUser(authentication));
	}

	@PatchMapping("/me/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void changePassword(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
		userService.changePassword(authentication.getName(), request, sessionId(authentication));
	}

	@PatchMapping("/me/profile")
	public AuthResponse updateProfile(
		@Valid @RequestBody UpdateProfileRequest request,
		Authentication authentication
	) {
		var user = userService.updateProfile(authentication.getName(), request);
		return authService.refresh(user, sessionId(authentication));
	}

	private User currentUser(Authentication authentication) {
		return userService.getByEmailRequired(authentication.getName());
	}

	private String sessionId(Authentication authentication) {
		return (String) authentication.getDetails();
	}
}
