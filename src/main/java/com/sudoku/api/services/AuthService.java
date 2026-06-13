package com.sudoku.api.services;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.dto.AuthRequest;
import com.sudoku.api.dto.AuthResponse;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.repositories.UserRepository;

@Service
public class AuthService {

	private final UserService userService;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final SudokuMapper mapper;

	public AuthService(
		UserService userService,
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		JwtService jwtService,
		SudokuMapper mapper
	) {
		this.userService = userService;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.mapper = mapper;
	}

	@Transactional
	public AuthResponse register(UserRequest request) {
		var user = userService.create(request);
		return new AuthResponse(jwtService.createToken(user), mapper.toUserResponse(user));
	}

	@Transactional(readOnly = true)
	public AuthResponse login(AuthRequest request) {
		var user = userRepository.findByEmail(request.email())
			.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new BadCredentialsException("Invalid credentials");
		}
		return new AuthResponse(jwtService.createToken(user), mapper.toUserResponse(user));
	}
}
