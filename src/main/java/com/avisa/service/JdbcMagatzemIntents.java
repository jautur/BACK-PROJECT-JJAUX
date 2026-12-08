package com.avisa.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Intents fallits de login a la taula intents_login. */
@Repository
class JdbcMagatzemIntents implements MagatzemIntents {

	private final JdbcTemplate jdbcTemplate;

	JdbcMagatzemIntents(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Optional<Estat> trobar(String clau) {
		return jdbcTemplate.query(
			"SELECT fallades, primera_fallada, bloquejat_fins FROM intents_login WHERE clau = ?",
			(rs, rowNum) -> new Estat(
				rs.getInt("fallades"),
				rs.getTimestamp("primera_fallada").toInstant(),
				rs.getTimestamp("bloquejat_fins") != null ? rs.getTimestamp("bloquejat_fins").toInstant() : null),
			clau).stream().findFirst();
	}

	@Override
	public void desar(String clau, Estat estat) {
		jdbcTemplate.update(
			"INSERT INTO intents_login (clau, fallades, primera_fallada, bloquejat_fins) VALUES (?, ?, ?, ?) "
				+ "ON CONFLICT (clau) DO UPDATE SET fallades = EXCLUDED.fallades, primera_fallada = EXCLUDED.primera_fallada, bloquejat_fins = EXCLUDED.bloquejat_fins",
			clau, estat.fallades(), Timestamp.from(estat.primeraFallada()),
			estat.bloquejatFins() != null ? Timestamp.from(estat.bloquejatFins()) : null);
	}

	@Override
	public void esborrar(String clau) {
		jdbcTemplate.update("DELETE FROM intents_login WHERE clau = ?", clau);
	}

	@Override
	public void netejarCaducats(Instant limitFinestra, Instant ara) {
		jdbcTemplate.update(
			"DELETE FROM intents_login WHERE primera_fallada < ? AND (bloquejat_fins IS NULL OR bloquejat_fins <= ?)",
			Timestamp.from(limitFinestra), Timestamp.from(ara));
	}
}
