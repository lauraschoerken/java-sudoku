package com.sudoku.api.models;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class GameResult {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private SudokuPuzzle puzzle;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private GameSession gameSession;

	@Enumerated(EnumType.STRING)
	private GameStatus status;

	@Enumerated(EnumType.STRING)
	private TimerMode timerMode;

	private int subgridSize;
	private int gridSize;

	@Enumerated(EnumType.STRING)
	private Difficulty difficulty;

	private int elapsedSeconds;
	private int mistakes;
	private int hintsUsed;
	private double completionPercent;
	private Instant startedAt;
	private Instant finishedAt;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public SudokuPuzzle getPuzzle() {
		return puzzle;
	}

	public void setPuzzle(SudokuPuzzle puzzle) {
		this.puzzle = puzzle;
	}

	public GameSession getGameSession() {
		return gameSession;
	}

	public void setGameSession(GameSession gameSession) {
		this.gameSession = gameSession;
	}

	public GameStatus getStatus() {
		return status;
	}

	public void setStatus(GameStatus status) {
		this.status = status;
	}

	public TimerMode getTimerMode() {
		return timerMode;
	}

	public void setTimerMode(TimerMode timerMode) {
		this.timerMode = timerMode;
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

	public int getElapsedSeconds() {
		return elapsedSeconds;
	}

	public void setElapsedSeconds(int elapsedSeconds) {
		this.elapsedSeconds = elapsedSeconds;
	}

	public int getMistakes() {
		return mistakes;
	}

	public void setMistakes(int mistakes) {
		this.mistakes = mistakes;
	}

	public int getHintsUsed() {
		return hintsUsed;
	}

	public void setHintsUsed(int hintsUsed) {
		this.hintsUsed = hintsUsed;
	}

	public double getCompletionPercent() {
		return completionPercent;
	}

	public void setCompletionPercent(double completionPercent) {
		this.completionPercent = completionPercent;
	}

	public Instant getStartedAt() {
		return startedAt;
	}

	public void setStartedAt(Instant startedAt) {
		this.startedAt = startedAt;
	}

	public Instant getFinishedAt() {
		return finishedAt;
	}

	public void setFinishedAt(Instant finishedAt) {
		this.finishedAt = finishedAt;
	}
}
