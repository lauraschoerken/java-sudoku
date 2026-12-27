package com.sudoku.api.services;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sudoku.api.dto.CalendarDayResponse;
import com.sudoku.api.dto.StatsBreakdownResponse;
import com.sudoku.api.dto.UserStatsResponse;
import com.sudoku.api.models.GameResult;
import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.GameStatus;
import com.sudoku.api.repositories.GameResultRepository;
import com.sudoku.api.repositories.GameSessionRepository;
import com.sudoku.api.repositories.UserDailySudokuResultRepository;

@Service
public class StatisticsService {

	private final GameResultRepository resultRepository;
	private final GameSessionRepository sessionRepository;
	private final GameService gameService;
	private final UserDailySudokuResultRepository dailyResultRepository;

	public StatisticsService(
		GameResultRepository resultRepository,
		GameSessionRepository sessionRepository,
		GameService gameService,
		UserDailySudokuResultRepository dailyResultRepository
	) {
		this.resultRepository = resultRepository;
		this.sessionRepository = sessionRepository;
		this.gameService = gameService;
		this.dailyResultRepository = dailyResultRepository;
	}

	@Transactional(readOnly = true)
	public UserStatsResponse userStats(Long userId) {
		var results = resultRepository.findByUserIdOrderByElapsedSecondsAsc(userId);
		long won = results.stream().filter(result -> result.getStatus() == GameStatus.WON).count();
		long lost = results.stream().filter(result -> result.getStatus() == GameStatus.LOST).count();
		int best = bestTime(results);
		int worst = results.stream().mapToInt(result -> result.getElapsedSeconds()).max().orElse(0);
		double average = results.stream().mapToInt(result -> result.getElapsedSeconds()).average().orElse(0);
		int mistakes = results.stream().mapToInt(result -> result.getMistakes()).sum();
		int hints = results.stream().mapToInt(result -> result.getHintsUsed()).sum();
		return new UserStatsResponse(
			results.size(),
			won,
			lost,
			best,
			worst,
			average,
			mistakes,
			hints,
			breakdown(results, result -> result.getDifficulty().name()),
			breakdown(results, result -> String.valueOf(result.getGridSize()))
		);
	}

	@Transactional(readOnly = true)
	public List<CalendarDayResponse> userCalendar(Long userId, int year, int month) {
		YearMonth yearMonth = YearMonth.of(year, month);
		var zone = ZoneId.systemDefault();
		var start = yearMonth.atDay(1).atStartOfDay(zone).toInstant();
		var end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
		List<GameSession> sessions = sessionRepository.findByUserIdAndStartedTrueAndStartedAtBetweenOrderByStartedAtAsc(
			userId,
			start,
			end
		);
		Map<LocalDate, List<GameSession>> byDay = sessions.stream()
			.collect(Collectors.groupingBy(session -> LocalDate.ofInstant(session.getStartedAt(), zone)));
		var dailyByDate = dailyResultRepository
			.findByUserIdAndDailySudokuPuzzleDateBetween(userId, yearMonth.atDay(1), yearMonth.atEndOfMonth())
			.stream()
			.collect(Collectors.toMap(
				result -> result.getDailySudoku().getPuzzleDate(),
				result -> result.getGameSession(),
				(left, right) -> right
			));

		List<CalendarDayResponse> days = new ArrayList<>();
		for (int day = 1; day <= yearMonth.lengthOfMonth(); day++) {
			LocalDate date = yearMonth.atDay(day);
			List<GameSession> daySessions = byDay.getOrDefault(date, List.of());
			long completed = daySessions.stream()
				.filter(session -> session.getStatus() == GameStatus.WON || session.getStatus() == GameStatus.LOST)
				.count();
			long pending = daySessions.stream()
				.filter(session -> session.getStatus() == GameStatus.IN_PROGRESS)
				.count();
			GameSession dailyGame = dailyByDate.get(date);
			boolean dailyCompleted = dailyGame != null
				&& dailyGame.getStatus() == GameStatus.WON
				&& gameService.isCompleted(dailyGame);
			boolean dailyStarted = dailyGame != null && !dailyCompleted;
			days.add(new CalendarDayResponse(
				date,
				completed,
				pending,
				dailyCompleted,
				dailyStarted,
				dailyGame == null ? null : dailyGame.getStatus(),
				dailyGame == null ? 0 : dailyGame.getMistakes()
			));
		}
		return days;
	}

	private Map<String, StatsBreakdownResponse> breakdown(
		List<GameResult> results,
		java.util.function.Function<GameResult, String> classifier
	) {
		return results.stream()
			.collect(Collectors.groupingBy(classifier))
			.entrySet()
			.stream()
			.sorted(Map.Entry.comparingByKey())
			.collect(Collectors.toMap(
				Map.Entry::getKey,
				entry -> breakdownValue(entry.getValue()),
				(left, right) -> left,
				java.util.LinkedHashMap::new
			));
	}

	/** Una partida perdida o abandonada a los pocos segundos no es una marca. */
	private int bestTime(List<GameResult> results) {
		return results.stream()
			.filter(result -> result.getStatus() == GameStatus.WON)
			.mapToInt(GameResult::getElapsedSeconds)
			.min()
			.orElse(0);
	}

	private StatsBreakdownResponse breakdownValue(List<GameResult> results) {
		long won = results.stream().filter(result -> result.getStatus() == GameStatus.WON).count();
		long lost = results.stream().filter(result -> result.getStatus() == GameStatus.LOST).count();
		int best = bestTime(results);
		double average = results.stream().mapToInt(GameResult::getElapsedSeconds).average().orElse(0);
		int mistakes = results.stream().mapToInt(GameResult::getMistakes).sum();
		int hints = results.stream().mapToInt(GameResult::getHintsUsed).sum();
		return new StatsBreakdownResponse(results.size(), won, lost, best, average, mistakes, hints);
	}
}
