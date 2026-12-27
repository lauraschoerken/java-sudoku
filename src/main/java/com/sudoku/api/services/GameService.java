package com.sudoku.api.services;

import java.time.Instant;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.dto.CellUpdateRequest;
import com.sudoku.api.dto.CreateGameRequest;
import com.sudoku.api.dto.FinishGameRequest;
import com.sudoku.api.dto.GameSettingsRequest;
import com.sudoku.api.dto.NotesUpdateRequest;
import com.sudoku.api.dto.ValidateCellRequest;
import com.sudoku.api.dto.ValidateCellResponse;
import com.sudoku.api.exceptions.InvalidMoveException;
import com.sudoku.api.exceptions.NotFoundException;
import com.sudoku.api.models.GameMove;
import com.sudoku.api.models.GameResult;
import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.GameStatus;
import com.sudoku.api.models.SudokuPuzzle;
import com.sudoku.api.models.TimerMode;
import com.sudoku.api.models.User;
import com.sudoku.api.repositories.GameMoveRepository;
import com.sudoku.api.repositories.GameResultRepository;
import com.sudoku.api.repositories.GameSessionRepository;
import com.sudoku.api.repositories.UserDailySudokuResultRepository;

@Service
public class GameService {

	private final SudokuPuzzleService puzzleService;
	private final SudokuGeneratorService generatorService;
	private final UserService userService;
	private final GameSessionRepository gameSessionRepository;
	private final GameMoveRepository gameMoveRepository;
	private final GameResultRepository gameResultRepository;
	private final UserDailySudokuResultRepository userDailySudokuResultRepository;

	public GameService(
		SudokuPuzzleService puzzleService,
		SudokuGeneratorService generatorService,
		UserService userService,
		GameSessionRepository gameSessionRepository,
		GameMoveRepository gameMoveRepository,
		GameResultRepository gameResultRepository,
		UserDailySudokuResultRepository userDailySudokuResultRepository
	) {
		this.puzzleService = puzzleService;
		this.generatorService = generatorService;
		this.userService = userService;
		this.gameSessionRepository = gameSessionRepository;
		this.gameMoveRepository = gameMoveRepository;
		this.gameResultRepository = gameResultRepository;
		this.userDailySudokuResultRepository = userDailySudokuResultRepository;
	}

	@Transactional
	public GameSession create(CreateGameRequest request) {
		SudokuPuzzle puzzle = puzzleService.generateAndSave(request.subgridSize(), request.difficulty());
		return createFromPuzzle(puzzle, request);
	}

	@Transactional
	public GameSession createFromPuzzleId(Long puzzleId, CreateGameRequest request) {
		return createFromPuzzle(puzzleService.getRequired(puzzleId), request);
	}

	@Transactional
	public GameSession createFromPuzzle(SudokuPuzzle puzzle, CreateGameRequest request) {
		GameSession game = new GameSession();
		if (request.userId() != null) game.setUser(userService.getRequired(request.userId()));
		game.setPuzzle(puzzle);
		game.setCurrentBoard(generatorService.copyBoard(puzzle.getInitialBoard()));
		game.setTimerMode(request.timerMode());
		game.setCountdownSeconds(request.countdownSeconds());
		game.setMaxErrors(request.maxErrors());
		game.setErrorWarningsEnabled(request.errorWarningsEnabled());
		return gameSessionRepository.save(game);
	}

	@Transactional(readOnly = true)
	public GameSession get(Long id) {
		return findRequired(id);
	}

	/** Responde «no existe» si la partida es de otra persona. */
	@Transactional(readOnly = true)
	public void requireAccess(Long id, Long userId) {
		User owner = findRequired(id).getUser();
		if (owner != null && !owner.getId().equals(userId)) throw new NotFoundException("Game not found");
	}

	@Transactional(readOnly = true)
	public List<GameSession> listByUser(Long userId) {
		userService.getRequired(userId);
		return gameSessionRepository.findByUserIdAndStartedTrueOrderByStartedAtDesc(userId);
	}

	@Transactional(readOnly = true)
	public GameSession activeForUser(Long userId) {
		userService.getRequired(userId);
		return gameSessionRepository.findFirstByUserIdAndDailyGameFalseAndStatusInOrderByStartedAtDesc(
			userId,
			List.of(GameStatus.IN_PROGRESS, GameStatus.PAUSED)
		).orElseThrow(() -> new NotFoundException("Active game not found"));
	}

	@Transactional
	public GameSession pause(Long id, Integer elapsedSeconds) {
		GameSession game = findRequired(id);
		if (game.getStatus() != GameStatus.IN_PROGRESS) {
			throw new InvalidMoveException("Only in-progress games can be paused");
		}
		if (elapsedSeconds != null && elapsedSeconds >= 0) game.setElapsedSeconds(elapsedSeconds);
		game.setStarted(true);
		game.setStatus(GameStatus.PAUSED);
		return gameSessionRepository.save(game);
	}

	@Transactional
	public GameSession resume(Long id) {
		GameSession game = findRequired(id);
		if (game.getStatus() != GameStatus.PAUSED && game.getStatus() != GameStatus.ABANDONED) {
			throw new InvalidMoveException("Only paused or abandoned games can be resumed");
		}
		game.setStatus(GameStatus.IN_PROGRESS);
		return gameSessionRepository.save(game);
	}

	@Transactional
	public GameSession updateElapsedTime(Long id, Integer elapsedSeconds) {
		GameSession game = findRequired(id);
		if (isOver(game)) return game;
		if (elapsedSeconds != null && elapsedSeconds >= 0) game.setElapsedSeconds(elapsedSeconds);
		return gameSessionRepository.save(game);
	}

	@Transactional
	public GameSession updateSettings(Long id, GameSettingsRequest request) {
		GameSession game = findRequired(id);
		if (game.getStatus() == GameStatus.WON || game.getStatus() == GameStatus.LOST) return game;
		if (request == null) return game;
		TimerMode mode = request.timerMode() == null ? TimerMode.NORMAL : request.timerMode();
		game.setTimerMode(mode);
		game.setCountdownSeconds(mode == TimerMode.COUNTDOWN ? request.countdownSeconds() : null);
		game.setMaxErrors(request.maxErrors());
		game.setErrorWarningsEnabled(!Boolean.FALSE.equals(request.errorWarningsEnabled()));
		return gameSessionRepository.save(game);
	}

	@Transactional
	public MoveResult updateCell(Long id, CellUpdateRequest request) {
		GameSession game = findRequired(id);
		assertPlayable(game);
		SudokuPuzzle puzzle = game.getPuzzle();
		validateCoordinates(puzzle, request.rowIndex(), request.colIndex());
		if (puzzle.getInitialBoard()[request.rowIndex()][request.colIndex()] != 0) {
			throw new InvalidMoveException("Cannot change a given cell");
		}
		String cellKey = noteKey(request.rowIndex(), request.colIndex());
		if (game.getHintedCells().contains(cellKey)) {
			throw new InvalidMoveException("Cannot change a hinted cell");
		}
		if (request.elapsedSeconds() != null && request.elapsedSeconds() >= 0) {
			game.setElapsedSeconds(request.elapsedSeconds());
			if (expireIfCountdownFinished(game)) {
				return new MoveResult(gameSessionRepository.save(game), false, false);
			}
		}

		int[][] board = game.getCurrentBoard();
		int value = request.value();
		if (value > puzzle.getGridSize()) throw new InvalidMoveException("Value is outside grid range");
		if (value != 0 || board[request.rowIndex()][request.colIndex()] != 0) game.setStarted(true);
		board[request.rowIndex()][request.colIndex()] = value;
		game.setCurrentBoard(board);

		// Accept any value consistent with Sudoku rules (multiple valid solutions support)
		boolean correct = value == 0 || isConsistentMove(board, request.rowIndex(), request.colIndex(), value, puzzle.getGridSize(), puzzle.getSubgridSize());
		if (!correct && game.isErrorWarningsEnabled() && value != 0) game.getErrorCells().add(cellKey);
		else game.getErrorCells().remove(cellKey);
		if (value != 0) recordMove(game, request, correct);
		if (!correct && game.isErrorWarningsEnabled()) {
			game.setMistakes(game.getMistakes() + 1);
			if (game.getMaxErrors() != null && game.getMistakes() >= game.getMaxErrors()) {
				game.setStatus(GameStatus.LOST);
				game.setFinishedAt(Instant.now());
				saveResult(game);
			}
		} else if (isCompleted(game)) {
			game.setStatus(GameStatus.WON);
			game.setFinishedAt(Instant.now());
			saveResult(game);
		}
		return new MoveResult(gameSessionRepository.save(game), correct, isCompleted(game));
	}

	@Transactional(readOnly = true)
	public ValidateCellResponse validateCell(Long id, ValidateCellRequest request) {
		GameSession game = findRequired(id);
		SudokuPuzzle puzzle = game.getPuzzle();
		validateCoordinates(puzzle, request.rowIndex(), request.colIndex());
		if (request.value() > puzzle.getGridSize()) throw new InvalidMoveException("Value is outside grid range");
		// Accept any value consistent with Sudoku rules (multiple valid solutions support)
		int[][] board = game.getCurrentBoard();
		boolean consistent = isConsistentMove(board, request.rowIndex(), request.colIndex(), request.value(), puzzle.getGridSize(), puzzle.getSubgridSize());
		int expected = puzzle.getSolutionBoard()[request.rowIndex()][request.colIndex()];
		return new ValidateCellResponse(consistent, expected);
	}

	@Transactional
	public void deleteGame(Long id, Long requestingUserId) {
		GameSession game = findRequired(id);
		if (game.getUser() == null || !game.getUser().getId().equals(requestingUserId)) {
			throw new InvalidMoveException("Cannot delete another user's game");
		}
		userDailySudokuResultRepository.findByGameSessionId(id).ifPresent(userDailySudokuResultRepository::delete);
		gameResultRepository.deleteByGameSessionId(id);
		gameMoveRepository.deleteAllByGameSessionId(id);
		gameSessionRepository.delete(game);
	}

	@Transactional
	public GameSession updateNotes(Long id, NotesUpdateRequest request) {
		GameSession game = findRequired(id);
		assertPlayable(game);
		validateCoordinates(game.getPuzzle(), request.rowIndex(), request.colIndex());
		String key = noteKey(request.rowIndex(), request.colIndex());
		Set<Integer> values = request.notes() == null ? Set.of() : new HashSet<>(request.notes());
		values.removeIf(value -> value < 1 || value > game.getPuzzle().getGridSize());
		if (values.isEmpty()) {
			game.getNotes().remove(key);
		} else {
			game.getNotes().put(key, values);
			game.setStarted(true);
		}
		return gameSessionRepository.save(game);
	}

	@Transactional
	public HintResult hint(Long id) {
		GameSession game = findRequired(id);
		assertPlayable(game);
		int[][] board = game.getCurrentBoard();
		int[][] solution = game.getPuzzle().getSolutionBoard();
		for (int row = 0; row < board.length; row++) {
			for (int col = 0; col < board.length; col++) {
				// Una pista que choque con lo ya escrito dejaria el tablero sin salida.
				if (board[row][col] == 0
					&& isConsistentMove(board, row, col, solution[row][col], board.length, game.getPuzzle().getSubgridSize())) {
					board[row][col] = solution[row][col];
					game.setCurrentBoard(board);
					game.setHintsUsed(game.getHintsUsed() + 1);
					game.getHintedCells().add(noteKey(row, col));
					game.getErrorCells().remove(noteKey(row, col));
					game.setStarted(true);
					if (isCompleted(game)) {
						game.setStatus(GameStatus.WON);
						game.setFinishedAt(Instant.now());
						saveResult(game);
					}
					return new HintResult(gameSessionRepository.save(game), row, col, solution[row][col]);
				}
			}
		}
		throw new InvalidMoveException("No hint available for this board");
	}

	@Transactional
	public GameResult finish(Long id, FinishGameRequest request) {
		GameSession game = findRequired(id);
		// Una partida ganada o perdida ya no cambia de resultado, pero su tiempo final llega despues de la ultima casilla.
		if (isOver(game)) {
			if (request.elapsedSeconds() != null && request.elapsedSeconds() > game.getElapsedSeconds()) {
				game.setElapsedSeconds(request.elapsedSeconds());
				gameSessionRepository.save(game);
			}
			return saveResult(game);
		}
		GameStatus status = request.status() == null ? GameStatus.ABANDONED : request.status();
		if (status == GameStatus.IN_PROGRESS || status == GameStatus.PAUSED) {
			throw new InvalidMoveException("A game can only finish as won, lost or abandoned");
		}
		if (request.elapsedSeconds() != null && request.elapsedSeconds() >= 0) game.setElapsedSeconds(request.elapsedSeconds());
		if (game.getTimerMode() == TimerMode.COUNTDOWN
			&& game.getCountdownSeconds() != null
			&& game.getElapsedSeconds() >= game.getCountdownSeconds()) {
			status = GameStatus.LOST;
		}
		if (status == GameStatus.WON && !isCompleted(game)) {
			throw new InvalidMoveException("Cannot finish as won before the board is complete");
		}
		if (status == GameStatus.WON || status == GameStatus.LOST) {
			game.setStarted(true);
		}
		game.setStatus(status);
		game.setFinishedAt(Instant.now());
		gameSessionRepository.save(game);
		return saveResult(game);
	}

	@Transactional
	public GameSession reset(Long id) {
		GameSession game = findRequired(id);
		game.setCurrentBoard(generatorService.copyBoard(game.getPuzzle().getInitialBoard()));
		game.setStatus(GameStatus.IN_PROGRESS);
		game.setFinishedAt(null);
		game.setElapsedSeconds(0);
		game.setMistakes(0);
		game.setHintsUsed(0);
		game.getNotes().clear();
		game.getErrorCells().clear();
		game.getHintedCells().clear();
		game.setStarted(false);
		if (game.isDailyGame()) {
			userDailySudokuResultRepository.findByGameSessionId(game.getId()).ifPresent(dailyResult -> {
				dailyResult.setGameResult(null);
				userDailySudokuResultRepository.save(dailyResult);
			});
		}
		gameResultRepository.deleteByGameSessionId(game.getId());
		return gameSessionRepository.save(game);
	}

	public boolean isCompleted(GameSession game) {
		int[][] current = game.getCurrentBoard();
		int[][] initial = game.getPuzzle().getInitialBoard();
		int size = game.getPuzzle().getGridSize();
		int subgridSize = game.getPuzzle().getSubgridSize();

		for (int row = 0; row < size; row++) {
			for (int col = 0; col < size; col++) {
				int value = current[row][col];
				int given = initial[row][col];
				if (value < 1 || value > size) return false;
				if (given != 0 && value != given) return false;
			}
		}
		for (int index = 0; index < size; index++) {
			if (!containsAllValues(row(current, index), size)) return false;
			if (!containsAllValues(column(current, index), size)) return false;
		}
		for (int row = 0; row < size; row += subgridSize) {
			for (int col = 0; col < size; col += subgridSize) {
				if (!containsAllValues(box(current, row, col, subgridSize), size)) return false;
			}
		}
		return true;
	}

	private GameSession findRequired(Long id) {
		return gameSessionRepository.findWithPuzzleAndUserById(id)
			.orElseThrow(() -> new NotFoundException("Game not found"));
	}

	private boolean isOver(GameSession game) {
		return game.getStatus() == GameStatus.WON || game.getStatus() == GameStatus.LOST;
	}

	private void assertPlayable(GameSession game) {
		if (game.getStatus() != GameStatus.IN_PROGRESS) {
			throw new InvalidMoveException("Game is not in progress");
		}
	}

	private void validateCoordinates(SudokuPuzzle puzzle, int row, int col) {
		if (row < 0 || col < 0 || row >= puzzle.getGridSize() || col >= puzzle.getGridSize()) {
			throw new InvalidMoveException("Cell is outside the board");
		}
	}

	private boolean isConsistentMove(int[][] board, int row, int col, int value, int size, int subgridSize) {
		// Check row
		for (int c = 0; c < size; c++) {
			if (c != col && board[row][c] == value) return false;
		}
		// Check column
		for (int r = 0; r < size; r++) {
			if (r != row && board[r][col] == value) return false;
		}
		// Check box
		int boxRow = (row / subgridSize) * subgridSize;
		int boxCol = (col / subgridSize) * subgridSize;
		for (int r = boxRow; r < boxRow + subgridSize; r++) {
			for (int c = boxCol; c < boxCol + subgridSize; c++) {
				if ((r != row || c != col) && board[r][c] == value) return false;
			}
		}
		return true;
	}

	private void recordMove(GameSession game, CellUpdateRequest request, boolean correct) {
		GameMove move = new GameMove();
		move.setGameSession(game);
		move.setRowIndex(request.rowIndex());
		move.setColIndex(request.colIndex());
		move.setValue(request.value());
		move.setCorrect(correct);
		gameMoveRepository.save(move);
	}

	private boolean expireIfCountdownFinished(GameSession game) {
		if (game.getTimerMode() != TimerMode.COUNTDOWN || game.getCountdownSeconds() == null) return false;
		if (game.getElapsedSeconds() < game.getCountdownSeconds()) return false;
		game.setStatus(GameStatus.LOST);
		game.setFinishedAt(Instant.now());
		saveResult(game);
		return true;
	}

	private GameResult saveResult(GameSession game) {
		GameResult result = gameResultRepository.findByGameSessionId(game.getId()).orElseGet(GameResult::new);
		result.setUser(game.getUser());
		result.setPuzzle(game.getPuzzle());
		result.setGameSession(game);
		result.setStatus(game.getStatus());
		result.setTimerMode(game.getTimerMode());
		result.setSubgridSize(game.getPuzzle().getSubgridSize());
		result.setGridSize(game.getPuzzle().getGridSize());
		result.setDifficulty(game.getPuzzle().getDifficulty());
		result.setElapsedSeconds(game.getElapsedSeconds());
		result.setMistakes(game.getMistakes());
		result.setHintsUsed(game.getHintsUsed());
		result.setCompletionPercent(completionPercent(game));
		result.setStartedAt(game.getStartedAt());
		result.setFinishedAt(game.getFinishedAt());
		GameResult saved = gameResultRepository.save(result);
		if (game.isDailyGame()) {
			userDailySudokuResultRepository.findByGameSessionId(game.getId()).ifPresent(dailyResult -> {
				dailyResult.setGameResult(saved);
				userDailySudokuResultRepository.save(dailyResult);
			});
		}
		return saved;
	}

	private double completionPercent(GameSession game) {
		int[][] current = game.getCurrentBoard();
		int total = current.length * current.length;
		int filled = 0;
		for (int[] row : current) {
			for (int value : row) {
				if (value != 0) filled++;
			}
		}
		return total == 0 ? 0 : filled * 100.0 / total;
	}

	private String noteKey(int row, int col) {
		return row + ":" + col;
	}

	private boolean containsAllValues(int[] values, int size) {
		if (values.length != size) return false;
		boolean[] seen = new boolean[size + 1];
		for (int value : values) {
			if (value < 1 || value > size || seen[value]) return false;
			seen[value] = true;
		}
		return true;
	}

	private int[] row(int[][] board, int rowIndex) {
		return board[rowIndex];
	}

	private int[] column(int[][] board, int colIndex) {
		int[] values = new int[board.length];
		for (int row = 0; row < board.length; row++) {
			values[row] = board[row][colIndex];
		}
		return values;
	}

	private int[] box(int[][] board, int startRow, int startCol, int subgridSize) {
		int[] values = new int[subgridSize * subgridSize];
		int index = 0;
		for (int row = 0; row < subgridSize; row++) {
			for (int col = 0; col < subgridSize; col++) {
				values[index++] = board[startRow + row][startCol + col];
			}
		}
		return values;
	}

	public record MoveResult(GameSession game, boolean correct, boolean completed) {
	}

	public record HintResult(GameSession game, int rowIndex, int colIndex, int value) {
	}
}
