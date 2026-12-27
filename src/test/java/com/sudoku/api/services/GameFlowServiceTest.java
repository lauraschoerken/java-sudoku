package com.sudoku.api.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.dto.CellUpdateRequest;
import com.sudoku.api.dto.CreateGameRequest;
import com.sudoku.api.dto.DailyGameSettingsRequest;
import com.sudoku.api.dto.FinishGameRequest;
import com.sudoku.api.dto.GameSettingsRequest;
import com.sudoku.api.dto.NotesUpdateRequest;
import com.sudoku.api.dto.ValidateCellRequest;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.dto.UpdateProfileRequest;
import com.sudoku.api.models.Difficulty;
import com.sudoku.api.models.GameStatus;
import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.SudokuPuzzle;
import com.sudoku.api.models.TimerMode;
import com.sudoku.api.repositories.GameResultRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GameFlowServiceTest {

	@Autowired
	private UserService userService;

	@Autowired
	private GameService gameService;

	@Autowired
	private DailySudokuService dailySudokuService;

	@Autowired
	private StatisticsService statisticsService;

	@Autowired
	private GameResultRepository gameResultRepository;

	@Test
	void updatesUsernameEmailAndAvatarTogether() {
		var user = userService.create(new UserRequest("profile-before", uniqueEmail(), "Password123!"));
		String nextEmail = uniqueEmail();

		var updated = userService.updateProfile(
			user.getEmail(),
			new UpdateProfileRequest("profile-after", nextEmail, "★")
		);

		assertThat(updated.getUsername()).isEqualTo("profile-after");
		assertThat(updated.getEmail()).isEqualTo(nextEmail);
		assertThat(updated.getAvatar()).isEqualTo("★");
		assertThat(userService.getByEmailRequired(nextEmail).getId()).isEqualTo(user.getId());
	}

	@Test
	void createsGameAndPersistsProgressNotesAndHint() {
		var user = userService.create(new UserRequest("player", uniqueEmail(), "Password123!"));
		var game = gameService.create(new CreateGameRequest(
			user.getId(),
			3,
			Difficulty.MEDIUM,
			TimerMode.NORMAL,
			null,
			3,
			true
		));
		var empty = firstEmptyCell(game.getCurrentBoard());

		var noted = gameService.updateNotes(game.getId(), new NotesUpdateRequest(
			empty.row(),
			empty.col(),
			Set.of(1, 2, 99)
		));

		assertThat(noted.getNotes()).containsEntry(empty.row() + ":" + empty.col(), Set.of(1, 2));

		var hint = gameService.hint(game.getId());

		assertThat(hint.game().getHintsUsed()).isEqualTo(1);
		assertThat(hint.game().getCurrentBoard()[hint.rowIndex()][hint.colIndex()]).isEqualTo(hint.value());

		var nextEmpty = firstEmptyCell(hint.game().getCurrentBoard());
		var solutionValue = game.getPuzzle().getSolutionBoard()[nextEmpty.row()][nextEmpty.col()];
		var move = gameService.updateCell(game.getId(), new CellUpdateRequest(
			nextEmpty.row(),
			nextEmpty.col(),
			solutionValue,
			12
		));

		assertThat(move.correct()).isTrue();
		assertThat(move.game().getElapsedSeconds()).isEqualTo(12);
		assertThat(move.game().getCurrentBoard()[nextEmpty.row()][nextEmpty.col()]).isEqualTo(solutionValue);
	}

	@Test
	void finishesGameOnceAndFeedsStatistics() {
		var user = userService.create(new UserRequest("stats", uniqueEmail(), "Password123!"));
		var game = gameService.create(new CreateGameRequest(
			user.getId(),
			2,
			Difficulty.MEDIUM,
			TimerMode.NORMAL,
			null,
			null,
			true
		));

		completeGame(game);
		gameService.finish(game.getId(), new FinishGameRequest(GameStatus.WON, 45));
		gameService.finish(game.getId(), new FinishGameRequest(GameStatus.WON, 45));

		assertThat(gameResultRepository.findAll())
			.filteredOn(result -> result.getGameSession().getId().equals(game.getId()))
			.hasSize(1);

		var stats = statisticsService.userStats(user.getId());

		assertThat(stats.playedGames()).isEqualTo(1);
		assertThat(stats.wonGames()).isEqualTo(1);
		assertThat(stats.bestTimeSeconds()).isEqualTo(45);
		assertThat(stats.averageTimeSeconds()).isEqualTo(45);
		assertThat(stats.byDifficulty()).containsKey(Difficulty.MEDIUM.name());
		assertThat(stats.byGridSize()).containsKey("4");
	}

	@Test
	void aFinishedGameKeepsItsResultAndLostGamesAreNotABestTime() {
		var user = userService.create(new UserRequest("lost", uniqueEmail(), "1"));
		var game = gameService.create(new CreateGameRequest(
			user.getId(),
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			null,
			true
		));

		gameService.finish(game.getId(), new FinishGameRequest(GameStatus.LOST, 3));
		gameService.finish(game.getId(), new FinishGameRequest(GameStatus.WON, 1));

		assertThat(gameService.get(game.getId()).getStatus()).isEqualTo(GameStatus.LOST);
		assertThat(gameService.updateElapsedTime(game.getId(), 1).getElapsedSeconds()).isEqualTo(3);
		assertThat(statisticsService.userStats(user.getId()).wonGames()).isZero();
		assertThat(statisticsService.userStats(user.getId()).bestTimeSeconds()).isZero();
	}

	@Test
	void pausePersistsElapsedTimeAndResetRestoresFreshGame() {
		var game = gameService.create(new CreateGameRequest(
			null,
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			null,
			true
		));

		var paused = gameService.pause(game.getId(), 17);
		assertThat(paused.getStatus()).isEqualTo(GameStatus.PAUSED);
		assertThat(paused.getElapsedSeconds()).isEqualTo(17);
		assertThat(paused.isStarted()).isTrue();

		var reset = gameService.reset(game.getId());
		assertThat(reset.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(reset.getElapsedSeconds()).isZero();
		assertThat(reset.getMistakes()).isZero();
		assertThat(reset.getHintsUsed()).isZero();
		assertThat(reset.isStarted()).isFalse();
	}

	@Test
	void cannotFinishAsWonBeforeBoardIsComplete() {
		var game = gameService.create(new CreateGameRequest(
			null,
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			null,
			true
		));

		org.assertj.core.api.Assertions.assertThatThrownBy(() ->
			gameService.finish(game.getId(), new FinishGameRequest(GameStatus.WON, 12))
		).hasMessageContaining("Cannot finish as won");
	}

	@Test
	void validatesCellWithoutChangingBoard() {
		var game = gameService.create(new CreateGameRequest(
			null,
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			null,
			true
		));
		var empty = firstEmptyCell(game.getCurrentBoard());
		int expected = game.getPuzzle().getSolutionBoard()[empty.row()][empty.col()];

		var validation = gameService.validateCell(game.getId(), new ValidateCellRequest(
			empty.row(),
			empty.col(),
			expected
		));
		var reloaded = gameService.get(game.getId());

		assertThat(validation.correct()).isTrue();
		assertThat(validation.expectedValue()).isEqualTo(expected);
		assertThat(reloaded.getCurrentBoard()[empty.row()][empty.col()]).isZero();
	}

	@Test
	void acceptsAnyValidCompletedBoardWhenPuzzleAllowsMultipleSolutions() {
		SudokuPuzzle puzzle = new SudokuPuzzle();
		puzzle.setSubgridSize(2);
		puzzle.setGridSize(4);
		puzzle.setDifficulty(Difficulty.EASY);
		puzzle.setInitialBoard(new int[][] {
			{ 0, 0, 0, 0 },
			{ 0, 0, 0, 0 },
			{ 0, 0, 0, 0 },
			{ 0, 0, 0, 0 },
		});
		puzzle.setSolutionBoard(new int[][] {
			{ 1, 2, 3, 4 },
			{ 3, 4, 1, 2 },
			{ 2, 1, 4, 3 },
			{ 4, 3, 2, 1 },
		});
		GameSession game = new GameSession();
		game.setPuzzle(puzzle);
		game.setCurrentBoard(new int[][] {
			{ 2, 1, 4, 3 },
			{ 4, 3, 2, 1 },
			{ 1, 2, 3, 4 },
			{ 3, 4, 1, 2 },
		});

		assertThat(gameService.isCompleted(game)).isTrue();
	}

	@Test
	void countdownGameExpiresWhenElapsedTimeReachesLimit() {
		var game = gameService.create(new CreateGameRequest(
			null,
			2,
			Difficulty.EASY,
			TimerMode.COUNTDOWN,
			10,
			null,
			true
		));
		var empty = firstEmptyCell(game.getCurrentBoard());
		int expected = game.getPuzzle().getSolutionBoard()[empty.row()][empty.col()];

		var move = gameService.updateCell(game.getId(), new CellUpdateRequest(
			empty.row(),
			empty.col(),
			expected,
			10
		));

		assertThat(move.game().getStatus()).isEqualTo(GameStatus.LOST);
		assertThat(gameResultRepository.findByGameSessionId(game.getId())).isPresent();
	}

	@Test
	void disabledErrorWarningsDoNotIncreaseMistakes() {
		var game = gameService.create(new CreateGameRequest(
			null,
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			1,
			false
		));
		var empty = firstEmptyCell(game.getCurrentBoard());
		int wrong = wrongValue(game.getPuzzle().getSolutionBoard()[empty.row()][empty.col()], game.getPuzzle().getGridSize());

		var move = gameService.updateCell(game.getId(), new CellUpdateRequest(
			empty.row(),
			empty.col(),
			wrong,
			5
		));

		assertThat(move.correct()).isFalse();
		assertThat(move.game().getMistakes()).isZero();
		assertThat(move.game().getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
	}

	@Test
	void activeGameCanChangeTimerModeWithoutLosingElapsedTime() {
		var game = gameService.create(new CreateGameRequest(
			null, 2, Difficulty.EASY, TimerMode.NORMAL, null, null, true
		));
		gameService.updateElapsedTime(game.getId(), 60);

		var countdown = gameService.updateSettings(
			game.getId(),
			new GameSettingsRequest(TimerMode.COUNTDOWN, 600, 5, true)
		);

		assertThat(countdown.getTimerMode()).isEqualTo(TimerMode.COUNTDOWN);
		assertThat(countdown.getCountdownSeconds()).isEqualTo(600);
		assertThat(countdown.getElapsedSeconds()).isEqualTo(60);
		assertThat(countdown.getCurrentBoard()).isDeepEqualTo(game.getCurrentBoard());

		var normal = gameService.updateSettings(
			game.getId(),
			new GameSettingsRequest(TimerMode.NORMAL, null, null, true)
		);
		assertThat(normal.getTimerMode()).isEqualTo(TimerMode.NORMAL);
		assertThat(normal.getCountdownSeconds()).isNull();
		assertThat(normal.getElapsedSeconds()).isEqualTo(60);
	}

	@Test
	void dailySudokuIsStablePerDateAndReusesUserGame() {
		var user = userService.create(new UserRequest("daily", uniqueEmail(), "Password123!"));
		var secondUser = userService.create(new UserRequest("daily-two", uniqueEmail(), "Password123!"));
		LocalDate date = LocalDate.of(2026, 6, 14);

		var daily = dailySudokuService.getOrCreate(date);
		var sameDaily = dailySudokuService.getOrCreate(date);
		var firstGame = dailySudokuService.start(date, user.getId());
		var secondGame = dailySudokuService.start(date, user.getId());
		var otherUserGame = dailySudokuService.start(date, secondUser.getId());

		assertThat(sameDaily.getId()).isEqualTo(daily.getId());
		assertThat(secondGame.getId()).isEqualTo(firstGame.getId());
		assertThat(firstGame.isDailyGame()).isTrue();
		assertThat(otherUserGame.getPuzzle().getId()).isEqualTo(firstGame.getPuzzle().getId());
		assertThat(dailySudokuService.result(date, user.getId()).getId()).isEqualTo(firstGame.getId());
		var calendarDay = statisticsService.userCalendar(user.getId(), date.getYear(), date.getMonthValue())
			.stream()
			.filter(day -> day.date().equals(date))
			.findFirst()
			.orElseThrow();
		assertThat(calendarDay.dailySudokuStarted()).isTrue();
		assertThat(calendarDay.dailySudokuStatus()).isEqualTo(GameStatus.IN_PROGRESS);
	}

	@Test
	void dailySudokuUsesAndUpdatesConfiguredTimer() {
		var user = userService.create(new UserRequest("daily-timer", uniqueEmail(), "Password123!"));
		LocalDate date = LocalDate.of(2026, 6, 16);
		var countdown = new DailyGameSettingsRequest(TimerMode.COUNTDOWN, 420, 4, true);

		var game = dailySudokuService.start(date, user.getId(), countdown);

		assertThat(game.getTimerMode()).isEqualTo(TimerMode.COUNTDOWN);
		assertThat(game.getCountdownSeconds()).isEqualTo(420);
		assertThat(game.getMaxErrors()).isEqualTo(4);
		assertThat(game.isErrorWarningsEnabled()).isTrue();

		var updated = dailySudokuService.start(
			date,
			user.getId(),
			new DailyGameSettingsRequest(TimerMode.NORMAL, null, null, false)
		);
		assertThat(updated.getId()).isEqualTo(game.getId());
		assertThat(updated.getTimerMode()).isEqualTo(TimerMode.NORMAL);
		assertThat(updated.getCountdownSeconds()).isNull();
		assertThat(updated.getMaxErrors()).isNull();
		assertThat(updated.isErrorWarningsEnabled()).isFalse();
	}

	@Test
	void unstartedGamesAreActiveButHiddenFromStatsListsAndCalendar() {
		var user = userService.create(new UserRequest("unstarted", uniqueEmail(), "Password123!"));
		var game = gameService.create(new CreateGameRequest(
			user.getId(),
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			null,
			true
		));
		var today = LocalDate.now();

		assertThat(game.isStarted()).isFalse();
		assertThat(gameService.activeForUser(user.getId()).getId()).isEqualTo(game.getId());
		assertThat(gameService.listByUser(user.getId())).isEmpty();

		var day = statisticsService.userCalendar(user.getId(), today.getYear(), today.getMonthValue()).stream()
			.filter(item -> item.date().equals(today))
			.findFirst()
			.orElseThrow();

		assertThat(day.pendingGames()).isZero();
		assertThat(day.completedGames()).isZero();
	}

	@Test
	void resetDailySudokuClearsProgressAndPreviousResult() {
		var user = userService.create(new UserRequest("daily-reset", uniqueEmail(), "Password123!"));
		LocalDate date = LocalDate.of(2026, 6, 15);
		var game = dailySudokuService.start(date, user.getId());
		var empty = firstEmptyCell(game.getCurrentBoard());
		int expected = game.getPuzzle().getSolutionBoard()[empty.row()][empty.col()];

		gameService.updateCell(game.getId(), new CellUpdateRequest(empty.row(), empty.col(), expected, 7));
		gameService.finish(game.getId(), new FinishGameRequest(GameStatus.ABANDONED, 7));

		assertThat(gameResultRepository.findByGameSessionId(game.getId())).isPresent();

		var reset = dailySudokuService.reset(date, user.getId());

		assertThat(reset.getId()).isEqualTo(game.getId());
		assertThat(reset.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(reset.getElapsedSeconds()).isZero();
		assertThat(reset.getMistakes()).isZero();
		assertThat(reset.getHintsUsed()).isZero();
		assertThat(reset.getFinishedAt()).isNull();
		assertThat(reset.getCurrentBoard()).isDeepEqualTo(reset.getPuzzle().getInitialBoard());
		assertThat(gameResultRepository.findByGameSessionId(game.getId())).isEmpty();
	}

	@Test
	void calendarCountsCompletedPendingAndDailyGames() {
		var user = userService.create(new UserRequest("calendar", uniqueEmail(), "Password123!"));
		var pending = gameService.create(new CreateGameRequest(
			user.getId(),
			3,
			Difficulty.MEDIUM,
			TimerMode.NORMAL,
			null,
			null,
			true
		));
		var finished = gameService.create(new CreateGameRequest(
			user.getId(),
			2,
			Difficulty.EASY,
			TimerMode.NORMAL,
			null,
			null,
			true
		));
		var daily = dailySudokuService.start(LocalDate.now(), user.getId());
		var pendingEmpty = firstEmptyCell(pending.getCurrentBoard());
		int pendingExpected = pending.getPuzzle().getSolutionBoard()[pendingEmpty.row()][pendingEmpty.col()];

		gameService.updateCell(pending.getId(), new CellUpdateRequest(pendingEmpty.row(), pendingEmpty.col(), pendingExpected, 10));
		completeGame(finished);
		completeGame(daily);
		gameService.finish(finished.getId(), new FinishGameRequest(GameStatus.WON, 30));
		gameService.finish(daily.getId(), new FinishGameRequest(GameStatus.WON, 40));

		var today = LocalDate.now();
		var day = statisticsService.userCalendar(user.getId(), today.getYear(), today.getMonthValue()).stream()
			.filter(item -> item.date().equals(today))
			.findFirst()
			.orElseThrow();

		assertThat(pending.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(day.pendingGames()).isEqualTo(1);
		assertThat(day.completedGames()).isEqualTo(2);
		assertThat(day.dailySudokuCompleted()).isTrue();
		assertThat(day.dailySudokuStatus()).isEqualTo(GameStatus.WON);
	}

	private Cell firstEmptyCell(int[][] board) {
		for (int row = 0; row < board.length; row++) {
			for (int col = 0; col < board[row].length; col++) {
				if (board[row][col] == 0) return new Cell(row, col);
			}
		}
		throw new AssertionError("Expected at least one empty cell");
	}

	private String uniqueEmail() {
		return "test-" + System.nanoTime() + "@example.com";
	}

	private void completeGame(GameSession game) {
		int[][] current = game.getCurrentBoard();
		int[][] solution = game.getPuzzle().getSolutionBoard();
		for (int row = 0; row < current.length; row++) {
			for (int col = 0; col < current[row].length; col++) {
				if (current[row][col] == 0) {
					gameService.updateCell(game.getId(), new CellUpdateRequest(row, col, solution[row][col], 0));
				}
			}
		}
	}

	private int wrongValue(int expected, int gridSize) {
		return expected == gridSize ? 1 : expected + 1;
	}

	private record Cell(int row, int col) {
	}
}
