package com.sudoku.api.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class SudokuPuzzle {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private int subgridSize;

	@Column(nullable = false)
	private int gridSize;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Difficulty difficulty;

	@Convert(converter = BoardJsonConverter.class)
	@Column(nullable = false, columnDefinition = "text")
	private int[][] initialBoard;

	@Convert(converter = BoardJsonConverter.class)
	@Column(nullable = false, columnDefinition = "text")
	private int[][] solutionBoard;

	@Column(nullable = false)
	private Instant createdAt = Instant.now();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public int getSubgridSize() {
		return subgridSize;
	}

	public void setSubgridSize(int subgridSize) {
		this.subgridSize = subgridSize;
	}

	public int getGridSize() {
		return gridSize;
	}

	public void setGridSize(int gridSize) {
		this.gridSize = gridSize;
	}

	public Difficulty getDifficulty() {
		return difficulty;
	}

	public void setDifficulty(Difficulty difficulty) {
		this.difficulty = difficulty;
	}

	public int[][] getInitialBoard() {
		return initialBoard;
	}

	public void setInitialBoard(int[][] initialBoard) {
		this.initialBoard = initialBoard;
	}

	public int[][] getSolutionBoard() {
		return solutionBoard;
	}

	public void setSolutionBoard(int[][] solutionBoard) {
		this.solutionBoard = solutionBoard;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}
}
