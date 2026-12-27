package com.sudoku.api.config;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sudoku.api.services.SessionService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final SessionService sessionService;

	public JwtAuthenticationFilter(SessionService sessionService) {
		this.sessionService = sessionService;
	}

	@Override
	protected void doFilterInternal(
		HttpServletRequest request,
		HttpServletResponse response,
		FilterChain filterChain
	) throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if (header != null
			&& header.startsWith("Bearer ")
			&& SecurityContextHolder.getContext().getAuthentication() == null) {
			sessionService.resolve(header.substring(7)).ifPresent(session -> {
				var user = session.getUser();
				var auth = new UsernamePasswordAuthenticationToken(
					user.getEmail(),
					null,
					List.of(new SimpleGrantedAuthority(user.isAdmin() ? "ROLE_ADMIN" : "ROLE_USER"))
				);
				auth.setDetails(session.getId());
				SecurityContextHolder.getContext().setAuthentication(auth);
			});
		}
		filterChain.doFilter(request, response);
	}
}
