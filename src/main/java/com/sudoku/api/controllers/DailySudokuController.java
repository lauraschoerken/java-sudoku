package com.sudoku.api.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.GameSessionResponse;
import com.sudoku.api.dto.DailyGameSettingsRequest;
import com.sudoku.api.dto.SudokuPuzzleResponse;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.DailySudokuService;
import com.sudoku.api.services.UserService;

@RestController
@RequestMapping("/api/daily-sudoku")
public class DailySudokuController {

	private final DailySudokuService dailySudokuService;
	private final UserService userService;
	private final SudokuMapper mapper;

	public DailySudokuController(DailySudokuService dailySudokuService, UserService userService, SudokuMapper mapper) {
		this.dailySudokuService = dailySudokuService;
		this.userService = userService;
		this.mapper = mapper;
	}

	@GetMapping("/today")
	public SudokuPuzzleResponse today() {
		return mapper.toPuzzleResponse(dailySudokuService.getOrCreate(LocalDate.now()).getPuzzle(), false);
	}

	@GetMapping("/{date}")
	public SudokuPuzzleResponse byDate(
		@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
	) {
		return mapper.toPuzzleResponse(dailySudokuService.getOrCreate(date).getPuzzle(), false);
	}

	@PostMapping("/{date}/start")
	public GameSessionResponse start(
		@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
		@RequestParam(required = false) Long userId,
		@RequestBody(required = false) DailyGameSettingsRequest settings,
		Authentication authentication
	) {
		return mapper.toGameResponse(dailySudokuService.start(date, resolveUserId(userId, authentication), settings));
	}

	@GetMapping("/{date}/result")
	public GameSessionResponse result(
		@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
		@RequestParam(required = false) Long userId,
		Authentication authentication
	) {
		return mapper.toGameResponse(dailySudokuService.result(date, resolveUserId(userId, authentication)));
	}

	@PostMapping("/{date}/reset")
	public GameSessionResponse reset(
		@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
		@RequestParam(required = false) Long userId,
		Authentication authentication
	) {
		return mapper.toGameResponse(dailySudokuService.reset(date, resolveUserId(userId, authentication)));
	}

	private Long resolveUserId(Long userId, Authentication authentication) {
		if (isRealUser(authentication)) {
			return userService.getByEmailRequired(authentication.getName()).getId();
		}
		return userId;
	}

	private boolean isRealUser(Authentication authentication) {
		return authentication != null
			&& authentication.isAuthenticated()
			&& !(authentication instanceof AnonymousAuthenticationToken);
	}
}
