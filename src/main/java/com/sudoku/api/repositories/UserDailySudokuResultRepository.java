package com.sudoku.api.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sudoku.api.models.UserDailySudokuResult;

public interface UserDailySudokuResultRepository extends JpaRepository<UserDailySudokuResult, Long> {
	Optional<UserDailySudokuResult> findByUserIdAndDailySudokuId(Long userId, Long dailySudokuId);
}
