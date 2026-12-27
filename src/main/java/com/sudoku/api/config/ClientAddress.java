package com.sudoku.api.config;

import jakarta.servlet.http.HttpServletRequest;

/** Direccion de quien llama, teniendo en cuenta los proxies de delante. */
public final class ClientAddress {

	private ClientAddress() {
	}

	public static String of(HttpServletRequest request) {
		for (String name : new String[] { "CF-Connecting-IP", "X-Real-IP" }) {
			String value = request.getHeader(name);
			if (value != null && !value.isBlank()) return value.trim();
		}
		return request.getRemoteAddr();
	}
}
