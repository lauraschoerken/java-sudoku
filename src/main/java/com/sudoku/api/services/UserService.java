package com.sudoku.api.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.sudoku.api.dto.ChangePasswordRequest;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.dto.UpdateProfileRequest;
import com.sudoku.api.exceptions.NotFoundException;
import com.sudoku.api.models.User;
import com.sudoku.api.repositories.UserRepository;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public User create(UserRequest request) {
		User user = new User();
		user.setUsername(request.username());
		user.setEmail(request.email());
		if (request.password() != null && !request.password().isBlank()) {
			user.setPasswordHash(passwordEncoder.encode(request.password()));
		}
		return userRepository.save(user);
	}

	@Transactional(readOnly = true)
	public User getRequired(Long userId) {
		return userRepository.findById(userId)
			.orElseThrow(() -> new NotFoundException("User not found"));
	}

	@Transactional(readOnly = true)
	public User getByEmailRequired(String email) {
		return userRepository.findByEmail(email)
			.orElseThrow(() -> new NotFoundException("User not found"));
	}

	@Transactional
	public void changePassword(String email, ChangePasswordRequest request) {
		User user = userRepository.findByEmail(email)
			.orElseThrow(() -> new NotFoundException("User not found"));
		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new BadCredentialsException("Current password is incorrect");
		}
		user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		userRepository.save(user);
	}

	@Transactional
	public User updateProfile(String currentEmail, UpdateProfileRequest request) {
		User user = getByEmailRequired(currentEmail);
		String username = request.username().trim();
		String email = request.email().trim().toLowerCase();
		userRepository.findByUsername(username)
			.filter(existing -> !existing.getId().equals(user.getId()))
			.ifPresent(existing -> { throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already in use"); });
		userRepository.findByEmail(email)
			.filter(existing -> !existing.getId().equals(user.getId()))
			.ifPresent(existing -> { throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use"); });
		user.setUsername(username);
		user.setEmail(email);
		user.setAvatar(request.avatar() == null || request.avatar().isBlank() ? null : request.avatar());
		return userRepository.save(user);
	}
}
