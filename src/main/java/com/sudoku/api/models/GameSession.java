package com.sudoku.api.models;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;

@Entity
public class GameSession {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(nullable = false)
	private SudokuPuzzle puzzle;

	@Lob
	@Convert(converter = BoardJsonConverter.class)
	@Column(nullable = false)
	private int[][] currentBoard;

	@Lob
	@Convert(converter = NotesJsonConverter.class)
	@Column(nullable = false)
	private Map<String, Set<Integer>> notes = new HashMap<>();

	@Lob
	@Convert(converter = StringSetJsonConverter.class)
	@Column(nullable = false, columnDefinition = "text default '[]'")
	private Set<String> errorCells = new HashSet<>();

	@Lob
	@Convert(converter = StringSetJsonConverter.class)
	@Column(nullable = false, columnDefinition = "text default '[]'")
	private Set<String> hintedCells = new HashSet<>();

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private GameStatus status = GameStatus.IN_PROGRESS;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TimerMode timerMode = TimerMode.NORMAL;

	private Integer countdownSeconds;
	private Integer maxErrors;
	private boolean errorWarningsEnabled;
	private int mistakes;
	private int hintsUsed;
	private int elapsedSeconds;
	private Instant startedAt = Instant.now();
	private Instant finishedAt;
	private boolean dailyGame;
	@Column(nullable = false, columnDefinition = "boolean default false")
	private boolean started;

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

	public int[][] getCurrentBoard() {
		return currentBoard;
	}

	public void setCurrentBoard(int[][] currentBoard) {
		this.currentBoard = currentBoard;
	}

	public Map<String, Set<Integer>> getNotes() {
		return notes;
	}

	public void setNotes(Map<String, Set<Integer>> notes) {
		this.notes = notes;
	}

	public Set<String> getErrorCells() {
		if (errorCells == null) errorCells = new HashSet<>();
		return errorCells;
	}

	public void setErrorCells(Set<String> errorCells) {
		this.errorCells = errorCells == null ? new HashSet<>() : errorCells;
	}

	public Set<String> getHintedCells() {
		if (hintedCells == null) hintedCells = new HashSet<>();
		return hintedCells;
	}

	public void setHintedCells(Set<String> hintedCells) {
		this.hintedCells = hintedCells == null ? new HashSet<>() : hintedCells;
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

	public Integer getCountdownSeconds() {
		return countdownSeconds;
	}

	public void setCountdownSeconds(Integer countdownSeconds) {
		this.countdownSeconds = countdownSeconds;
	}

	public Integer getMaxErrors() {
		return maxErrors;
	}

	public void setMaxErrors(Integer maxErrors) {
		this.maxErrors = maxErrors;
	}

	public boolean isErrorWarningsEnabled() {
		return errorWarningsEnabled;
	}

	public void setErrorWarningsEnabled(boolean errorWarningsEnabled) {
		this.errorWarningsEnabled = errorWarningsEnabled;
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

	public int getElapsedSeconds() {
		return elapsedSeconds;
	}

	public void setElapsedSeconds(int elapsedSeconds) {
		this.elapsedSeconds = elapsedSeconds;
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

	public boolean isDailyGame() {
		return dailyGame;
	}

	public void setDailyGame(boolean dailyGame) {
		this.dailyGame = dailyGame;
	}

	public boolean isStarted() {
		return started;
	}

	public void setStarted(boolean started) {
		this.started = started;
	}
}
