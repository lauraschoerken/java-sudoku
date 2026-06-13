package com.sudoku.api.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.exceptions.NotFoundException;
import com.sudoku.api.models.User;
import com.sudoku.api.repositories.UserRepository;

@Service
public class UserService {

	private final UserRepository userRepository;

	public UserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional
	public User create(UserRequest request) {
		User user = new User();
		user.setUsername(request.username());
		user.setEmail(request.email());
		if (request.password() != null && !request.password().isBlank()) {
			user.setPasswordHash("{noop}" + request.password());
		}
		return userRepository.save(user);
	}

	@Transactional(readOnly = true)
	public User getRequired(Long userId) {
		return userRepository.findById(userId)
			.orElseThrow(() -> new NotFoundException("User not found"));
	}
}
