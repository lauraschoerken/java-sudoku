package com.sudoku.api.services;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Frena los intentos de entrada seguidos, por cuenta y por direccion. Vive en memoria. */
@Component
public class AttemptLimiter {

	static final int PER_ACCOUNT = 10;
	static final int PER_ADDRESS = 50;
	private static final Duration WINDOW = Duration.ofMinutes(5);
	private static final int MAX_KEYS = 10_000;

	private record Entry(int count, Instant until) {
	}

	private final Map<String, Entry> attempts = new LinkedHashMap<>() {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
			return size() > MAX_KEYS;
		}
	};

	public synchronized void check(String account, String address) {
		if (count("account:" + account) >= PER_ACCOUNT || count("address:" + address) >= PER_ADDRESS) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts, try again in a few minutes");
		}
	}

	public synchronized void fail(String account, String address) {
		add("account:" + account);
		add("address:" + address);
	}

	public synchronized void succeed(String account) {
		attempts.remove("account:" + account);
	}

	public synchronized void reset() {
		attempts.clear();
	}

	private int count(String key) {
		Entry entry = attempts.get(key);
		return entry == null || entry.until().isBefore(Instant.now()) ? 0 : entry.count();
	}

	private void add(String key) {
		int count = count(key);
		Instant until = count == 0 ? Instant.now().plus(WINDOW) : attempts.get(key).until();
		attempts.put(key, new Entry(count + 1, until));
	}
}
