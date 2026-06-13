package com.sudoku.api.models;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class DailySudoku {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private LocalDate puzzleDate;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private SudokuPuzzle puzzle;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDate getPuzzleDate() {
		return puzzleDate;
	}

	public void setPuzzleDate(LocalDate puzzleDate) {
		this.puzzleDate = puzzleDate;
	}

	public SudokuPuzzle getPuzzle() {
		return puzzle;
	}

	public void setPuzzle(SudokuPuzzle puzzle) {
		this.puzzle = puzzle;
	}
}
