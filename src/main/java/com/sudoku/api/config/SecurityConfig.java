package com.sudoku.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.sudoku.api.repositories.UserRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private final JwtAuthenticationFilter jwtAuthenticationFilter;

	public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
		this.jwtAuthenticationFilter = jwtAuthenticationFilter;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
			.cors(Customizer.withDefaults())
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/h2-console/**", "/api/auth/register", "/api/auth/login").permitAll()
				.requestMatchers("/api/auth/me").authenticated()
				.requestMatchers("/api/users/me/**").authenticated()
				// User history is private, including lookups by numeric ID.
				.requestMatchers(HttpMethod.GET, "/api/users/*/stats", "/api/users/*/games", "/api/users/*/calendar").authenticated()
				// Game reads are public; mutations require auth when a user is associated (ownership checked in service)
				.requestMatchers(HttpMethod.GET, "/api/games/**").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/from-puzzle/**").permitAll()
				.requestMatchers(HttpMethod.PATCH, "/api/games/**").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/*/validate").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/*/hint").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/*/pause").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/*/resume").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/*/reset").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/games/*/finish").permitAll()
				// Sudoku generation is public; daily participation and print packs require a session.
				.requestMatchers("/api/sudokus/**").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/daily-sudoku/today", "/api/daily-sudoku/*").permitAll()
				.requestMatchers("/api/daily-sudoku/**", "/api/print/**").authenticated()
				.anyRequest().authenticated()
			)
			.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
			.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
			.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	UserDetailsService userDetailsService(UserRepository userRepository) {
		return email -> userRepository.findByEmail(email)
			.map(user -> org.springframework.security.core.userdetails.User
				.withUsername(user.getEmail())
				.password(user.getPasswordHash())
				.roles("USER")
				.build())
			.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}
}
