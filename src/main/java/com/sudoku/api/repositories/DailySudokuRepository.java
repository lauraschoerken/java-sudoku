package com.sudoku.api.repositories;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.DailySudoku;

public interface DailySudokuRepository extends JpaRepository<DailySudoku, Long> {
	@EntityGraph(attributePaths = { "puzzle" })
	Optional<DailySudoku> findByPuzzleDate(LocalDate puzzleDate);
}
