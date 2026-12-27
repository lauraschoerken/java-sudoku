package com.sudoku.api.services;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sudoku.api.dto.ChangePasswordRequest;
import com.sudoku.api.dto.UpdateProfileRequest;
import com.sudoku.api.dto.UserAccessRequest;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.exceptions.NotFoundException;
import com.sudoku.api.models.User;
import com.sudoku.api.repositories.UserRepository;

@Service
public class UserService {

	/** BCrypt ignora lo que pase de aqui. */
	private static final int MAX_PASSWORD_BYTES = 72;

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final SessionService sessionService;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, SessionService sessionService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.sessionService = sessionService;
	}

	@Transactional
	public User create(UserRequest request) {
		User user = new User();
		user.setUsername(availableUsername(request.username(), null));
		user.setEmail(availableEmail(request.email(), null));
		user.setPasswordHash(encode(request.password()));
		user.setAdmin(userRepository.count() == 0);
		return userRepository.save(user);
	}

	@Transactional(readOnly = true)
	public boolean isEmpty() {
		return userRepository.count() == 0;
	}

	@Transactional(readOnly = true)
	public List<User> list() {
		return userRepository.findAll(Sort.by("id"));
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

	/** Busca por nombre de usuario o por correo, sin distinguir mayusculas. */
	@Transactional(readOnly = true)
	public Optional<User> findByIdentifier(String identifier) {
		return identifier.contains("@")
			? userRepository.findByEmailIgnoreCase(identifier)
			: userRepository.findByUsernameIgnoreCase(identifier);
	}

	/** Cambia la contrasena propia y cierra las demas sesiones. */
	@Transactional
	public void changePassword(String email, ChangePasswordRequest request, String currentSessionId) {
		User user = getByEmailRequired(email);
		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			// No es un 401: la sesion sigue siendo valida.
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
		}
		user.setPasswordHash(encode(request.newPassword()));
		userRepository.save(user);
		sessionService.closeOthers(user.getId(), currentSessionId);
	}

	/** Un administrador cambia el acceso de otra persona. Si cambia la contrasena, cierra sus sesiones. */
	@Transactional
	public User updateAccess(Long userId, UserAccessRequest request, String adminEmail) {
		User user = getRequired(userId);
		if (request.username() != null) user.setUsername(availableUsername(request.username(), user.getId()));
		if (request.password() != null) {
			if (user.getEmail().equals(adminEmail)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Change your own password from your account");
			}
			user.setPasswordHash(encode(request.password()));
			sessionService.closeAll(user.getId());
		}
		return userRepository.save(user);
	}

	@Transactional
	public User updateProfile(String currentEmail, UpdateProfileRequest request) {
		User user = getByEmailRequired(currentEmail);
		user.setUsername(availableUsername(request.username(), user.getId()));
		user.setEmail(availableEmail(request.email(), user.getId()));
		user.setAvatar(request.avatar() == null || request.avatar().isBlank() ? null : request.avatar());
		return userRepository.save(user);
	}

	private String availableUsername(String value, Long ownId) {
		String username = value.trim();
		if (username.isEmpty() || username.contains("@")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username cannot be empty or contain @");
		}
		userRepository.findByUsernameIgnoreCase(username)
			.filter(existing -> !existing.getId().equals(ownId))
			.ifPresent(existing -> { throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already in use"); });
		return username;
	}

	private String availableEmail(String value, Long ownId) {
		String email = value.trim().toLowerCase(Locale.ROOT);
		userRepository.findByEmailIgnoreCase(email)
			.filter(existing -> !existing.getId().equals(ownId))
			.ifPresent(existing -> { throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use"); });
		return email;
	}

	private String encode(String password) {
		if (password == null || password.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password cannot be empty");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too long");
		}
		return passwordEncoder.encode(password);
	}
}
