package com.sudoku.api.controllers;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.CalendarDayResponse;
import com.sudoku.api.dto.GameSessionResponse;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.dto.UserResponse;
import com.sudoku.api.dto.UserStatsResponse;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.StatisticsService;
import com.sudoku.api.services.GameService;
import com.sudoku.api.services.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;
	private final GameService gameService;
	private final StatisticsService statisticsService;
	private final SudokuMapper mapper;

	public UserController(
		UserService userService,
		GameService gameService,
		StatisticsService statisticsService,
		SudokuMapper mapper
	) {
		this.userService = userService;
		this.gameService = gameService;
		this.statisticsService = statisticsService;
		this.mapper = mapper;
	}

	@PostMapping
	public UserResponse create(@Valid @RequestBody UserRequest request) {
		return mapper.toUserResponse(userService.create(request));
	}

	@GetMapping("/{id}/stats")
	public UserStatsResponse stats(@PathVariable Long id) {
		userService.getRequired(id);
		return statisticsService.userStats(id);
	}

	@GetMapping("/{id}/games")
	public List<GameSessionResponse> games(@PathVariable Long id) {
		return gameService.listByUser(id).stream()
			.map(mapper::toGameResponse)
			.toList();
	}

	@GetMapping("/{id}/calendar")
	public List<CalendarDayResponse> calendar(
		@PathVariable Long id,
		@RequestParam int year,
		@RequestParam int month
	) {
		userService.getRequired(id);
		return statisticsService.userCalendar(id, year, month);
	}
}
