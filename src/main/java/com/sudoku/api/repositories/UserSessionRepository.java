package com.sudoku.api.repositories;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sudoku.api.models.UserSession;

public interface UserSessionRepository extends JpaRepository<UserSession, String> {

	@EntityGraph(attributePaths = { "user" })
	Optional<UserSession> findByIdAndExpiresAtAfter(String id, Instant now);

	List<UserSession> findByUserIdAndExpiresAtAfterOrderByLastSeenAtDesc(Long userId, Instant now);

	@Modifying
	@Query("update UserSession s set s.lastSeenAt = :now where s.id = :id")
	int touch(@Param("id") String id, @Param("now") Instant now);

	@Modifying
	@Query("delete from UserSession s where s.id = :id and s.user.id = :userId")
	int close(@Param("id") String id, @Param("userId") Long userId);

	@Modifying
	@Query("delete from UserSession s where s.user.id = :userId and s.id <> :keepId")
	int closeOthers(@Param("userId") Long userId, @Param("keepId") String keepId);

	@Modifying
	@Query("delete from UserSession s where s.user.id = :userId")
	int closeAll(@Param("userId") Long userId);

	@Modifying
	@Query("delete from UserSession s where s.expiresAt < :now")
	int deleteExpired(@Param("now") Instant now);
}
