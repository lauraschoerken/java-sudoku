package com.sudoku.api.controllers;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sudoku.api.dto.GenerateSudokuRequest;
import com.sudoku.api.dto.PrintPackRequest;
import com.sudoku.api.dto.SudokuPuzzleResponse;
import com.sudoku.api.mappers.SudokuMapper;
import com.sudoku.api.services.PrintService;
import com.sudoku.api.services.SudokuPuzzleService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class SudokuController {

	private final SudokuPuzzleService puzzleService;
	private final PrintService printService;
	private final SudokuMapper mapper;

	public SudokuController(
		SudokuPuzzleService puzzleService,
		PrintService printService,
		SudokuMapper mapper
	) {
		this.puzzleService = puzzleService;
		this.printService = printService;
		this.mapper = mapper;
	}

	@PostMapping("/sudokus/generate")
	public SudokuPuzzleResponse generate(@Valid @RequestBody GenerateSudokuRequest request) {
		return mapper.toPuzzleResponse(
			puzzleService.generateAndSave(request.subgridSize(), request.difficulty()),
			true
		);
	}

	@PostMapping("/print/sudokus")
	public List<SudokuPuzzleResponse> printPack(@Valid @RequestBody PrintPackRequest request) {
		return printService.generatePack(request).stream()
			.map(puzzle -> mapper.toPuzzleResponse(puzzle, request.includeSolutions()))
			.toList();
	}
}
