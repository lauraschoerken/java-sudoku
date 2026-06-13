package com.sudoku.api.config;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sudoku.api.repositories.UserRepository;
import com.sudoku.api.services.JwtService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final JwtService jwtService;
	private final UserRepository userRepository;

	public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
		this.jwtService = jwtService;
		this.userRepository = userRepository;
	}

	@Override
	protected void doFilterInternal(
		HttpServletRequest request,
		HttpServletResponse response,
		FilterChain filterChain
	) throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if (header != null && header.startsWith("Bearer ")) {
			String email = jwtService.getSubject(header.substring(7));
			if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
				userRepository.findByEmail(email).ifPresent(user -> {
					var auth = new UsernamePasswordAuthenticationToken(
						user.getEmail(),
						null,
						List.of(new SimpleGrantedAuthority("ROLE_USER"))
					);
					SecurityContextHolder.getContext().setAuthentication(auth);
				});
			}
		}
		filterChain.doFilter(request, response);
	}
}
