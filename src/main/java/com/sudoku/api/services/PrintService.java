package com.sudoku.api.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.sudoku.api.dto.PrintPackRequest;
import com.sudoku.api.models.SudokuPuzzle;

@Service
public class PrintService {

	private final SudokuPuzzleService puzzleService;

	public PrintService(SudokuPuzzleService puzzleService) {
		this.puzzleService = puzzleService;
	}

	public List<SudokuPuzzle> generatePack(PrintPackRequest request) {
		List<SudokuPuzzle> pack = new ArrayList<>();
		for (int i = 0; i < request.quantity(); i++) {
			pack.add(puzzleService.generateAndSave(request.subgridSize(), request.difficulty()));
		}
		return pack;
	}
}
