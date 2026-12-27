package com.sudoku.api.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.repositories.UserRepository;

/** Si nadie administra, lo hace la cuenta mas antigua. */
@Component
public class FirstAdmin implements ApplicationRunner {

	private final UserRepository userRepository;

	public FirstAdmin(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (userRepository.existsByAdminTrue()) return;
		userRepository.findFirstByOrderByIdAsc().ifPresent(user -> user.setAdmin(true));
	}
}
