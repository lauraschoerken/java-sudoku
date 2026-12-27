package com.sudoku.api.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudoku.api.dto.UserRequest;
import com.sudoku.api.repositories.UserRepository;
import com.sudoku.api.services.AttemptLimiter;
import com.sudoku.api.services.UserService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccessTest {

	private static final ObjectMapper JSON = new ObjectMapper();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AttemptLimiter attemptLimiter;

	@Autowired
	private UserService userService;

	private record Reply(int status, JsonNode body) {
	}

	private record Account(Long id, String username, String email, String token) {
	}

	@BeforeEach
	void clearAttempts() {
		attemptLimiter.reset();
	}

	@Test
	void signsInWithUsernameOrEmailIgnoringCaseAndAcceptsOneCharacterPasswords() throws Exception {
		var ana = register("Ana");

		assertThat(login(ana.username().toUpperCase(), "1").status()).isEqualTo(200);
		assertThat(login(ana.email().toUpperCase(), "1").status()).isEqualTo(200);
		assertThat(call(HttpMethod.POST, "/api/auth/login", null, Map.of("email", ana.email(), "password", "1")).status()).isEqualTo(200);
		assertThat(login(ana.username(), "2").status()).isEqualTo(401);
	}

	@Test
	void rejectsRepeatedNamesAndEmptyPasswords() throws Exception {
		var ana = register("Ana");
		var boss = admin();

		assertThat(call(HttpMethod.POST, "/api/users", boss.token(),
			Map.of("username", ana.username().toLowerCase(), "email", "otra@example.com", "password", "1")).status()).isEqualTo(409);
		assertThat(call(HttpMethod.POST, "/api/users", boss.token(),
			Map.of("username", "otra", "email", ana.email().toUpperCase(), "password", "1")).status()).isEqualTo(409);
		assertThat(call(HttpMethod.POST, "/api/users", boss.token(),
			Map.of("username", "otra", "email", "otra@example.com", "password", "")).status()).isEqualTo(400);
		assertThat(call(HttpMethod.POST, "/api/users", boss.token(),
			Map.of("username", "otra@casa", "email", "otra@example.com", "password", "1")).status()).isEqualTo(400);
	}

	@Test
	void onlyAnAdminCreatesAccounts() throws Exception {
		var ana = register("Ana");
		var body = Map.of("username", "nueva", "email", "nueva@example.com", "password", "1");

		assertThat(call(HttpMethod.POST, "/api/auth/register", null, body).status()).isEqualTo(403);
		assertThat(call(HttpMethod.POST, "/api/users", null, body).status()).isEqualTo(401);
		assertThat(call(HttpMethod.POST, "/api/users", ana.token(), body).status()).isEqualTo(403);

		assertThat(call(HttpMethod.POST, "/api/users", admin().token(), body).status()).isEqualTo(200);
		assertThat(login("nueva", "1").status()).isEqualTo(200);
	}

	@Test
	void theFirstAccountRegistersAndAdministers() throws Exception {
		assertThat(userService.isEmpty()).isTrue();

		var first = call(HttpMethod.POST, "/api/auth/register", null, Map.of("username", "primera", "email", "primera@example.com", "password", "1"));
		assertThat(first.status()).isEqualTo(200);
		assertThat(first.body().path("user").path("admin").asBoolean()).isTrue();
	}

	@Test
	void sessionsLastAYearAndCanBeClosedOneByOne() throws Exception {
		var ana = register("Ana");
		String phone = login(ana.username(), "1").body().path("token").asText();

		var sessions = call(HttpMethod.GET, "/api/auth/sessions", ana.token(), null).body();
		assertThat(sessions).hasSize(2);
		JsonNode other = sessions.get(0).path("current").asBoolean() ? sessions.get(1) : sessions.get(0);
		assertThat(java.time.Instant.parse(other.path("expiresAt").asText()))
			.isAfter(java.time.Instant.now().plus(java.time.Duration.ofDays(364)));

		assertThat(call(HttpMethod.DELETE, "/api/auth/sessions/" + other.path("id").asText(), ana.token(), null).status()).isEqualTo(204);
		assertThat(me(phone)).isEqualTo(401);
		assertThat(me(ana.token())).isEqualTo(200);

		assertThat(call(HttpMethod.POST, "/api/auth/logout", ana.token(), null).status()).isEqualTo(204);
		assertThat(me(ana.token())).isEqualTo(401);
	}

	@Test
	void nobodyClosesTheSessionsOfSomeoneElse() throws Exception {
		var ana = register("Ana");
		var eva = register("Eva");
		String anaSession = call(HttpMethod.GET, "/api/auth/sessions", ana.token(), null).body().get(0).path("id").asText();

		assertThat(call(HttpMethod.DELETE, "/api/auth/sessions/" + anaSession, eva.token(), null).status()).isEqualTo(404);
		assertThat(me(ana.token())).isEqualTo(200);
	}

	@Test
	void changingThePasswordClosesOtherSessionsAndKeepsThisOne() throws Exception {
		var ana = register("Ana");
		String phone = login(ana.username(), "1").body().path("token").asText();

		assertThat(call(HttpMethod.PATCH, "/api/auth/me/password", ana.token(),
			Map.of("currentPassword", "mal", "newPassword", "2")).status()).isEqualTo(400);
		assertThat(me(phone)).isEqualTo(200);

		assertThat(call(HttpMethod.PATCH, "/api/auth/me/password", ana.token(),
			Map.of("currentPassword", "1", "newPassword", "2")).status()).isEqualTo(204);
		assertThat(me(phone)).isEqualTo(401);
		assertThat(me(ana.token())).isEqualTo(200);
		assertThat(login(ana.username(), "2").status()).isEqualTo(200);
	}

	@Test
	void editingTheProfileKeepsTheSessionAndReportsRepeatedNames() throws Exception {
		var ana = register("Ana");
		var eva = register("Eva");

		assertThat(call(HttpMethod.PATCH, "/api/auth/me/profile", ana.token(),
			Map.of("username", eva.username(), "email", ana.email())).status()).isEqualTo(409);

		var saved = call(HttpMethod.PATCH, "/api/auth/me/profile", ana.token(),
			Map.of("username", ana.username(), "email", "nuevo-" + ana.email()));
		assertThat(saved.status()).isEqualTo(200);
		assertThat(me(saved.body().path("token").asText())).isEqualTo(200);
		assertThat(me(ana.token())).isEqualTo(200);
	}

	@Test
	void onlyAnAdminResetsTheAccessOfOthers() throws Exception {
		var boss = register("Jefa");
		var ana = register("Ana");
		userRepository.findById(boss.id()).orElseThrow().setAdmin(true);
		userRepository.findById(ana.id()).orElseThrow().setAdmin(false);
		userRepository.flush();
		String path = "/api/admin/users/" + ana.id() + "/access";

		assertThat(call(HttpMethod.PUT, path, ana.token(), Map.of("password", "9")).status()).isEqualTo(403);
		assertThat(call(HttpMethod.GET, "/api/admin/users", null, null).status()).isEqualTo(401);
		assertThat(call(HttpMethod.PUT, "/api/admin/users/" + boss.id() + "/access", boss.token(), Map.of("password", "9")).status()).isEqualTo(400);

		assertThat(call(HttpMethod.PUT, path, boss.token(), Map.of("password", "9", "username", "anita" + ana.id())).status()).isEqualTo(200);
		assertThat(me(ana.token())).isEqualTo(401);
		assertThat(login("anita" + ana.id(), "9").status()).isEqualTo(200);
	}

	@Test
	void gamesWithAnOwnerOnlyAnswerToTheirOwner() throws Exception {
		var ana = register("Ana");
		var eva = register("Eva");
		var game = Map.of("userId", ana.id(), "subgridSize", 2, "difficulty", "EASY", "timerMode", "NORMAL", "errorWarningsEnabled", true);
		String mine = "/api/games/" + call(HttpMethod.POST, "/api/games", ana.token(), game).body().path("id").asLong();

		assertThat(call(HttpMethod.GET, mine, ana.token(), null).status()).isEqualTo(200);
		for (String stranger : new String[] { eva.token(), null }) {
			assertThat(call(HttpMethod.GET, mine, stranger, null).status()).isEqualTo(404);
			assertThat(call(HttpMethod.POST, mine + "/reset", stranger, null).status()).isEqualTo(404);
			assertThat(call(HttpMethod.POST, mine + "/hint", stranger, null).status()).isEqualTo(404);
			assertThat(call(HttpMethod.PATCH, mine + "/time", stranger, Map.of("elapsedSeconds", 5)).status()).isEqualTo(404);
			assertThat(call(HttpMethod.POST, mine + "/finish", stranger, Map.of("status", "LOST")).status()).isEqualTo(404);
		}
		assertThat(call(HttpMethod.GET, "/api/users/" + ana.id() + "/games", eva.token(), null).status()).isEqualTo(404);
		assertThat(call(HttpMethod.GET, "/api/users/" + ana.id() + "/stats", eva.token(), null).status()).isEqualTo(404);

		// Un invitado juega sin cuenta, pero no puede apuntarle la partida a nadie.
		var guest = call(HttpMethod.POST, "/api/games", null, game).body();
		assertThat(guest.path("userId").isNull()).isTrue();
		assertThat(call(HttpMethod.GET, "/api/games/" + guest.path("id").asLong(), null, null).status()).isEqualTo(200);
		assertThat(call(HttpMethod.GET, "/api/games/active", null, null).status()).isEqualTo(401);
	}

	@Test
	void slowsDownRepeatedAttempts() throws Exception {
		var ana = register("Ana");
		for (int i = 0; i < 10; i++) assertThat(login(ana.username(), "mal").status()).isEqualTo(401);

		assertThat(login(ana.username(), "1").status()).isEqualTo(429);
	}

	@Test
	void onlyServesDailySudokusFromTheCalendar() throws Exception {
		assertThat(call(HttpMethod.GET, "/api/daily-sudoku/2999-01-01", null, null).status()).isEqualTo(404);
		assertThat(call(HttpMethod.GET, "/api/daily-sudoku/1999-01-01", null, null).status()).isEqualTo(404);
		assertThat(call(HttpMethod.GET, "/api/daily-sudoku/today", null, null).status()).isEqualTo(200);
	}

	private Account register(String name) throws Exception {
		String username = name + UUID.randomUUID().toString().substring(0, 8);
		String email = username.toLowerCase() + "@example.com";
		userService.create(new UserRequest(username, email, "1")).setAdmin(false);
		var reply = login(username, "1");
		assertThat(reply.status()).isEqualTo(200);
		return new Account(reply.body().path("user").path("id").asLong(), username, email, reply.body().path("token").asText());
	}

	private Account admin() throws Exception {
		var boss = register("Jefa");
		userRepository.findById(boss.id()).orElseThrow().setAdmin(true);
		userRepository.flush();
		return boss;
	}

	private Reply login(String identifier, String password) throws Exception {
		return call(HttpMethod.POST, "/api/auth/login", null, Map.of("identifier", identifier, "password", password));
	}

	private int me(String token) throws Exception {
		return call(HttpMethod.GET, "/api/auth/me", token, null).status();
	}

	private Reply call(HttpMethod method, String path, String token, Object body) throws Exception {
		var builder = request(method, path);
		if (token != null) builder.header("Authorization", "Bearer " + token);
		if (body != null) builder.contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsString(body));
		var response = mvc.perform(builder).andReturn().getResponse();
		String text = response.getContentAsString();
		return new Reply(response.getStatus(), text.isEmpty() ? JSON.nullNode() : JSON.readTree(text));
	}
}
