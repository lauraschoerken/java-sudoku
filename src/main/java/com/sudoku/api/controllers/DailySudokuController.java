package com.sudoku.api.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.GameSessionResponse;
import com.sudoku.api.dto.SudokuPuzzleResponse;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.DailySudokuService;

@RestController
@RequestMapping("/api/daily-sudoku")
public class DailySudokuController {

	private final DailySudokuService dailySudokuService;
	private final SudokuMapper mapper;

	public DailySudokuController(DailySudokuService dailySudokuService, SudokuMapper mapper) {
		this.dailySudokuService = dailySudokuService;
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
		@RequestParam(required = false) Long userId
	) {
		return mapper.toGameResponse(dailySudokuService.start(date, userId));
	}

	@GetMapping("/{date}/result")
	public GameSessionResponse result(
		@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
		@RequestParam Long userId
	) {
		return mapper.toGameResponse(dailySudokuService.result(date, userId));
	}
}
