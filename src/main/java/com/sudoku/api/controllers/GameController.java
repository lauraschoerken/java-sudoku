package com.sudoku.api.controllers;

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
import com.sudoku.api.dto.GameSessionResponse;
import com.sudoku.api.dto.HintResponse;
import com.sudoku.api.dto.NotesUpdateRequest;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.GameService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/games")
public class GameController {

	private final GameService gameService;
	private final SudokuMapper mapper;

	public GameController(GameService gameService, SudokuMapper mapper) {
		this.gameService = gameService;
		this.mapper = mapper;
	}

	@PostMapping
	public GameSessionResponse create(@Valid @RequestBody CreateGameRequest request) {
		return mapper.toGameResponse(gameService.create(request));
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
	public GameSessionResponse pause(@PathVariable Long id) {
		return mapper.toGameResponse(gameService.pause(id));
	}

	@PostMapping("/{id}/resume")
	public GameSessionResponse resume(@PathVariable Long id) {
		return mapper.toGameResponse(gameService.resume(id));
	}

	@PostMapping("/{id}/finish")
	public GameSessionResponse finish(
		@PathVariable Long id,
		@RequestBody FinishGameRequest request
	) {
		gameService.finish(id, request);
		return mapper.toGameResponse(gameService.get(id));
	}
}
