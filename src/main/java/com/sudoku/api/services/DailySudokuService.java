package com.sudoku.api.services;

import java.time.LocalDate;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.dto.CreateGameRequest;
import com.sudoku.api.dto.DailyGameSettingsRequest;
import com.sudoku.api.exceptions.NotFoundException;
import com.sudoku.api.models.DailySudoku;
import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.TimerMode;
import com.sudoku.api.models.UserDailySudokuResult;
import com.sudoku.api.repositories.DailySudokuRepository;
import com.sudoku.api.repositories.GameSessionRepository;
import com.sudoku.api.repositories.UserDailySudokuResultRepository;

@Service
public class DailySudokuService {

	private final DailySudokuRepository dailySudokuRepository;
	private final UserDailySudokuResultRepository userDailySudokuResultRepository;
	private final SudokuPuzzleService puzzleService;
	private final GameService gameService;
	private final GameSessionRepository gameSessionRepository;

	public DailySudokuService(
		DailySudokuRepository dailySudokuRepository,
		UserDailySudokuResultRepository userDailySudokuResultRepository,
		SudokuPuzzleService puzzleService,
		GameService gameService,
		GameSessionRepository gameSessionRepository
	) {
		this.dailySudokuRepository = dailySudokuRepository;
		this.userDailySudokuResultRepository = userDailySudokuResultRepository;
		this.puzzleService = puzzleService;
		this.gameService = gameService;
		this.gameSessionRepository = gameSessionRepository;
	}

	@Transactional
	public synchronized DailySudoku getOrCreate(LocalDate date) {
		var existing = dailySudokuRepository.findByPuzzleDate(date);
		if (existing.isPresent()
			&& existing.get().getPuzzle().getSubgridSize() == 3
			&& existing.get().getPuzzle().getDifficulty() == Difficulty.MEDIUM) {
			return existing.get();
		}
		if (existing.isPresent()) {
			DailySudoku daily = existing.get();
			daily.setPuzzle(puzzleService.generateAndSave(3, Difficulty.MEDIUM));
			return dailySudokuRepository.save(daily);
		}
		return dailySudokuRepository.findByPuzzleDate(date).orElseGet(() -> {
			DailySudoku daily = new DailySudoku();
			daily.setPuzzleDate(date);
			daily.setPuzzle(puzzleService.generateAndSave(3, Difficulty.MEDIUM));
			return dailySudokuRepository.save(daily);
		});
	}

	/** Pre-generates tomorrow's daily sudoku at midnight so the first user never waits. */
	@Scheduled(cron = "0 0 0 * * *")
	@Transactional
	public void preGenerateTomorrow() {
		getOrCreate(LocalDate.now().plusDays(1));
	}

	@Transactional
	public GameSession start(LocalDate date, Long userId) {
		return start(date, userId, null);
	}

	@Transactional
	public GameSession start(LocalDate date, Long userId, DailyGameSettingsRequest settings) {
		DailySudoku daily = getOrCreate(date);
		if (userId != null) {
			var existing = userDailySudokuResultRepository.findByUserIdAndDailySudokuId(userId, daily.getId());
			if (existing.isPresent() && existing.get().getGameSession().getPuzzle().getId().equals(daily.getPuzzle().getId())) {
				GameSession game = existing.get().getGameSession();
				applySettings(game, settings);
				return gameSessionRepository.save(game);
			}
			if (existing.isPresent()) gameService.deleteGame(existing.get().getGameSession().getId(), userId);
		}
		GameSession game = gameService.createFromPuzzle(
			daily.getPuzzle(),
			new CreateGameRequest(userId, daily.getPuzzle().getSubgridSize(), daily.getPuzzle().getDifficulty(),
				settings != null && settings.timerMode() != null ? settings.timerMode() : TimerMode.NORMAL,
				settings != null ? settings.countdownSeconds() : null,
				settings != null ? settings.maxErrors() : null,
				settings == null || !Boolean.FALSE.equals(settings.errorWarningsEnabled()))
		);
		game.setDailyGame(true);
		GameSession saved = gameSessionRepository.save(game);
		if (userId != null) {
			UserDailySudokuResult result = new UserDailySudokuResult();
			result.setUser(saved.getUser());
			result.setDailySudoku(daily);
			result.setGameSession(saved);
			userDailySudokuResultRepository.save(result);
		}
		return saved;
	}

	private void applySettings(GameSession game, DailyGameSettingsRequest settings) {
		if (settings == null) return;
		TimerMode mode = settings.timerMode() == null ? TimerMode.NORMAL : settings.timerMode();
		game.setTimerMode(mode);
		game.setCountdownSeconds(mode == TimerMode.COUNTDOWN ? settings.countdownSeconds() : null);
		game.setMaxErrors(settings.maxErrors());
		game.setErrorWarningsEnabled(!Boolean.FALSE.equals(settings.errorWarningsEnabled()));
	}

	@Transactional
	public GameSession result(LocalDate date, Long userId) {
		DailySudoku daily = getOrCreate(date);
		return userDailySudokuResultRepository.findByUserIdAndDailySudokuId(userId, daily.getId())
			.filter(result -> result.getGameSession().getPuzzle().getId().equals(daily.getPuzzle().getId()))
			.map(result -> result.getGameSession())
			.orElseThrow(() -> new NotFoundException("Daily sudoku result not found"));
	}

	@Transactional
	public GameSession reset(LocalDate date, Long userId) {
		GameSession game = result(date, userId);
		return gameService.reset(game.getId());
	}
}
