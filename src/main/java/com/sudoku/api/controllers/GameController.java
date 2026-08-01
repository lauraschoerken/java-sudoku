package com.sudoku.api.controllers;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.CellUpdateRequest;
import com.sudoku.api.dto.CellUpdateResponse;
import com.sudoku.api.dto.CreateGameRequest;
import com.sudoku.api.dto.FinishGameRequest;
import com.sudoku.api.dto.ElapsedTimeRequest;
import com.sudoku.api.dto.GameSessionResponse;
import com.sudoku.api.dto.GameSettingsRequest;
import com.sudoku.api.dto.HintResponse;
import com.sudoku.api.dto.NotesUpdateRequest;
import com.sudoku.api.dto.PauseGameRequest;
import com.sudoku.api.dto.ValidateCellRequest;
import com.sudoku.api.dto.ValidateCellResponse;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.GameService;
import com.sudoku.api.services.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/games")
public class GameController {

	private final GameService gameService;
	private final UserService userService;
	private final SudokuMapper mapper;

	public GameController(GameService gameService, UserService userService, SudokuMapper mapper) {
		this.gameService = gameService;
		this.userService = userService;
		this.mapper = mapper;
	}

	@PostMapping
	public GameSessionResponse create(@Valid @RequestBody CreateGameRequest request, Authentication authentication) {
		return mapper.toGameResponse(gameService.create(withAuthenticatedUser(request, authentication)));
	}

	@PostMapping("/from-puzzle/{puzzleId}")
	public GameSessionResponse createFromPuzzle(
		@PathVariable Long puzzleId,
		@Valid @RequestBody CreateGameRequest request,
		Authentication authentication
	) {
		return mapper.toGameResponse(gameService.createFromPuzzleId(puzzleId, withAuthenticatedUser(request, authentication)));
	}

	@GetMapping("/active")
	public GameSessionResponse active(Authentication authentication) {
		var user = userService.getByEmailRequired(authentication.getName());
		return mapper.toGameResponse(gameService.activeForUser(user.getId()));
	}

	@GetMapping("/{id}")
	public GameSessionResponse get(@PathVariable Long id) {
		return mapper.toGameResponse(gameService.get(id));
	}

	@PatchMapping("/{id}/cell")
	public CellUpdateResponse updateCell(
		@PathVariable Long id,
		@Valid @RequestBody CellUpdateRequest request
	) {
		var result = gameService.updateCell(id, request);
		return new CellUpdateResponse(
			mapper.toGameResponse(result.game()),
			result.correct(),
			result.completed()
		);
	}

	@PatchMapping("/{id}/notes")
	public GameSessionResponse updateNotes(
		@PathVariable Long id,
		@Valid @RequestBody NotesUpdateRequest request
	) {
		return mapper.toGameResponse(gameService.updateNotes(id, request));
	}

	@PostMapping("/{id}/validate")
	public ValidateCellResponse validateCell(
		@PathVariable Long id,
		@Valid @RequestBody ValidateCellRequest request
	) {
		return gameService.validateCell(id, request);
	}

	@PostMapping("/{id}/hint")
	public HintResponse hint(@PathVariable Long id) {
		var result = gameService.hint(id);
		return new HintResponse(
			mapper.toGameResponse(result.game()),
			result.rowIndex(),
			result.colIndex(),
			result.value()
		);
	}

	@PostMapping("/{id}/pause")
	public GameSessionResponse pause(@PathVariable Long id, @RequestBody(required = false) PauseGameRequest request) {
		return mapper.toGameResponse(gameService.pause(id, request == null ? null : request.elapsedSeconds()));
	}

	@PostMapping("/{id}/resume")
	public GameSessionResponse resume(@PathVariable Long id) {
		return mapper.toGameResponse(gameService.resume(id));
	}

	@PatchMapping("/{id}/time")
	public GameSessionResponse updateTime(@PathVariable Long id, @RequestBody ElapsedTimeRequest request) {
		return mapper.toGameResponse(gameService.updateElapsedTime(id, request == null ? null : request.elapsedSeconds()));
	}

	@PatchMapping("/{id}/settings")
	public GameSessionResponse updateSettings(@PathVariable Long id, @RequestBody GameSettingsRequest request) {
		return mapper.toGameResponse(gameService.updateSettings(id, request));
	}

	@PostMapping("/{id}/reset")
	public GameSessionResponse reset(@PathVariable Long id) {
		return mapper.toGameResponse(gameService.reset(id));
	}

	@PostMapping("/{id}/finish")
	public GameSessionResponse finish(
		@PathVariable Long id,
		@RequestBody FinishGameRequest request
	) {
		gameService.finish(id, request);
		return mapper.toGameResponse(gameService.get(id));
	}

	private CreateGameRequest withAuthenticatedUser(CreateGameRequest request, Authentication authentication) {
		if (!isRealUser(authentication)) return request;
		var user = userService.getByEmailRequired(authentication.getName());
		return new CreateGameRequest(
			user.getId(),
			request.subgridSize(),
			request.difficulty(),
			request.timerMode(),
			request.countdownSeconds(),
			request.maxErrors(),
			request.errorWarningsEnabled()
		);
	}

	private boolean isRealUser(Authentication authentication) {
		return authentication != null
			&& authentication.isAuthenticated()
			&& !(authentication instanceof AnonymousAuthenticationToken);
	}
}
