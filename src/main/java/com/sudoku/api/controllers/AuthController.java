package com.sudoku.api.controllers;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.AuthRequest;
import com.sudoku.api.dto.AuthResponse;
import com.sudoku.api.dto.ChangePasswordRequest;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.dto.UserResponse;
import com.sudoku.api.dto.UpdateProfileRequest;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.AuthService;
import com.sudoku.api.services.UserService;
import com.sudoku.api.services.JwtService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final UserService userService;
	private final SudokuMapper mapper;
	private final JwtService jwtService;

	public AuthController(AuthService authService, UserService userService, SudokuMapper mapper, JwtService jwtService) {
		this.authService = authService;
		this.userService = userService;
		this.mapper = mapper;
		this.jwtService = jwtService;
	}

	@PostMapping("/register")
	public AuthResponse register(@Valid @RequestBody UserRequest request) {
		return authService.register(request);
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody AuthRequest request) {
		return authService.login(request);
	}

	@GetMapping("/me")
	public UserResponse me(Authentication authentication) {
		return mapper.toUserResponse(userService.getByEmailRequired(authentication.getName()));
	}

	@PatchMapping("/me/password")
	public void changePassword(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
		userService.changePassword(authentication.getName(), request);
	}

	@PatchMapping("/me/profile")
	public AuthResponse updateProfile(
		@Valid @RequestBody UpdateProfileRequest request,
		Authentication authentication
	) {
		var user = userService.updateProfile(authentication.getName(), request);
		return new AuthResponse(jwtService.createToken(user), mapper.toUserResponse(user));
	}
}
