package com.sudoku.api.mappers;

import org.springframework.stereotype.Component;

import com.sudoku.api.dto.GameSessionResponse;
import com.sudoku.api.dto.SudokuPuzzleResponse;
import com.sudoku.api.dto.UserResponse;
import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.SudokuPuzzle;
import com.sudoku.api.models.User;

@Component
public class SudokuMapper {

	public SudokuPuzzleResponse toPuzzleResponse(SudokuPuzzle puzzle, boolean includeSolution) {
		return new SudokuPuzzleResponse(
			puzzle.getId(),
			puzzle.getSubgridSize(),
			puzzle.getGridSize(),
			puzzle.getDifficulty(),
			puzzle.getInitialBoard(),
			includeSolution ? puzzle.getSolutionBoard() : null
		);
	}

	public GameSessionResponse toGameResponse(GameSession game) {
		Long userId = game.getUser() == null ? null : game.getUser().getId();
		SudokuPuzzle puzzle = game.getPuzzle();
		return new GameSessionResponse(
			game.getId(),
			userId,
			puzzle.getId(),
			puzzle.getSubgridSize(),
			puzzle.getGridSize(),
			puzzle.getDifficulty(),
			puzzle.getInitialBoard(),
			game.getCurrentBoard(),
			game.getNotes(),
			game.getErrorCells(),
			game.getHintedCells(),
			game.getStatus(),
			game.getTimerMode(),
			game.getCountdownSeconds(),
			game.getMaxErrors(),
			game.isErrorWarningsEnabled(),
			game.getMistakes(),
			game.getHintsUsed(),
			game.getElapsedSeconds(),
			game.getStartedAt(),
			game.getFinishedAt(),
			game.isDailyGame(),
			game.isStarted()
		);
	}

	public UserResponse toUserResponse(User user) {
		return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getAvatar(), user.isAdmin());
	}
}
