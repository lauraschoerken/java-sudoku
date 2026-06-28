package com.sudoku.api.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.SudokuPuzzle;
import com.sudoku.api.repositories.SudokuPuzzleRepository;
import com.sudoku.api.exceptions.NotFoundException;

@Service
public class SudokuPuzzleService {

	private final SudokuGeneratorService generatorService;
	private final SudokuPuzzleRepository puzzleRepository;

	public SudokuPuzzleService(
		SudokuGeneratorService generatorService,
		SudokuPuzzleRepository puzzleRepository
	) {
		this.generatorService = generatorService;
		this.puzzleRepository = puzzleRepository;
	}

	@Transactional
	public SudokuPuzzle generateAndSave(int subgridSize, Difficulty difficulty) {
		return puzzleRepository.save(generatorService.generate(subgridSize, difficulty));
	}

	@Transactional(readOnly = true)
	public SudokuPuzzle getRequired(Long id) {
		return puzzleRepository.findById(id)
			.orElseThrow(() -> new NotFoundException("Sudoku puzzle not found"));
	}
}
