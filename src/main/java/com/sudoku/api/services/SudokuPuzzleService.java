package com.sudoku.api.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.SudokuPuzzle;
import com.sudoku.api.repositories.SudokuPuzzleRepository;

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
}
