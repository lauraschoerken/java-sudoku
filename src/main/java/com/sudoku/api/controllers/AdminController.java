package com.sudoku.api.controllers;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.UserAccessRequest;
import com.sudoku.api.dto.UserResponse;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {

	private final UserService userService;
	private final SudokuMapper mapper;

	public AdminController(UserService userService, SudokuMapper mapper) {
		this.userService = userService;
		this.mapper = mapper;
	}

	@GetMapping
	public List<UserResponse> list() {
		return userService.list().stream().map(mapper::toUserResponse).toList();
	}

	@PutMapping("/{id}/access")
	public UserResponse updateAccess(
		@PathVariable Long id,
		@Valid @RequestBody UserAccessRequest request,
		Authentication authentication
	) {
		return mapper.toUserResponse(userService.updateAccess(id, request, authentication.getName()));
	}
}
