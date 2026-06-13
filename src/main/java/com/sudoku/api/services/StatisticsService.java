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
import com.sudoku.api.dto.UserStatsResponse;
import com.sudoku.api.models.GameSession;
import com.sudoku.api.models.GameStatus;
import com.sudoku.api.repositories.GameResultRepository;
import com.sudoku.api.repositories.GameSessionRepository;

@Service
public class StatisticsService {

	private final GameResultRepository resultRepository;
	private final GameSessionRepository sessionRepository;

	public StatisticsService(
		GameResultRepository resultRepository,
		GameSessionRepository sessionRepository
	) {
		this.resultRepository = resultRepository;
		this.sessionRepository = sessionRepository;
	}

	@Transactional(readOnly = true)
	public UserStatsResponse userStats(Long userId) {
		var results = resultRepository.findByUserIdOrderByElapsedSecondsAsc(userId);
		long won = results.stream().filter(result -> result.getStatus() == GameStatus.WON).count();
		long lost = results.stream().filter(result -> result.getStatus() == GameStatus.LOST).count();
		int best = results.isEmpty() ? 0 : results.get(0).getElapsedSeconds();
		int worst = results.stream().mapToInt(result -> result.getElapsedSeconds()).max().orElse(0);
		double average = results.stream().mapToInt(result -> result.getElapsedSeconds()).average().orElse(0);
		int mistakes = results.stream().mapToInt(result -> result.getMistakes()).sum();
		int hints = results.stream().mapToInt(result -> result.getHintsUsed()).sum();
		return new UserStatsResponse(results.size(), won, lost, best, worst, average, mistakes, hints);
	}

	@Transactional(readOnly = true)
	public List<CalendarDayResponse> userCalendar(Long userId, int year, int month) {
		YearMonth yearMonth = YearMonth.of(year, month);
		var zone = ZoneId.systemDefault();
		var start = yearMonth.atDay(1).atStartOfDay(zone).toInstant();
		var end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
		List<GameSession> sessions = sessionRepository.findByUserIdAndStartedAtBetweenOrderByStartedAtAsc(
			userId,
			start,
			end
		);
		Map<LocalDate, List<GameSession>> byDay = sessions.stream()
			.collect(Collectors.groupingBy(session -> LocalDate.ofInstant(session.getStartedAt(), zone)));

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
			boolean dailyCompleted = daySessions.stream()
				.anyMatch(session -> session.isDailyGame() && session.getStatus() == GameStatus.WON);
			days.add(new CalendarDayResponse(date, completed, pending, dailyCompleted));
		}
		return days;
	}
}
