package com.sudoku.api.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.SudokuPuzzle;

public interface SudokuPuzzleRepository extends JpaRepository<SudokuPuzzle, Long> {
}
