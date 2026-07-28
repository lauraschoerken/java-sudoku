package com.sudoku.api.config;

import java.sql.Connection;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Converts legacy PostgreSQL large-object references back to their JSON text. */
@Component
public class PostgreSqlJsonMigration implements ApplicationRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(PostgreSqlJsonMigration.class);
	private final DataSource dataSource;

	public PostgreSqlJsonMigration(DataSource dataSource) {
		this.dataSource = dataSource;
	}

	@Override
	public void run(ApplicationArguments args) {
		try (Connection connection = dataSource.getConnection()) {
			if (!"PostgreSQL".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName())) return;
			migrateColumn(connection, "game_session", "current_board");
			migrateColumn(connection, "game_session", "notes");
			migrateColumn(connection, "sudoku_puzzle", "initial_board");
			migrateColumn(connection, "sudoku_puzzle", "solution_board");
		} catch (Exception exception) {
			LOGGER.error("No se pudieron migrar los tableros JSON antiguos de PostgreSQL", exception);
		}
	}

	private void migrateColumn(Connection connection, String table, String column) throws Exception {
		String sql = "UPDATE " + table
			+ " SET " + column + " = convert_from(lo_get(" + column + "::oid), 'UTF8')"
			+ " WHERE " + column + " ~ '^[0-9]+$'"
			+ " AND EXISTS (SELECT 1 FROM pg_largeobject WHERE loid = " + column + "::oid)";
		try (var statement = connection.createStatement()) {
			int migrated = statement.executeUpdate(sql);
			if (migrated > 0) LOGGER.info("Migrados {} valores OID en {}.{}", migrated, table, column);
		}
	}
}
