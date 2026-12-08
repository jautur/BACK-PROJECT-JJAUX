package com.avisa.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Codis de recuperació pendents a la taula codis_recuperacio. */
@Repository
class JdbcMagatzemCodis implements MagatzemCodis {

	private final JdbcTemplate jdbcTemplate;

	JdbcMagatzemCodis(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Optional<Pendent> trobar(String usuariId) {
		return jdbcTemplate.query(
			"SELECT codi_hash, caducitat, intents_fallits FROM codis_recuperacio WHERE usuari_id = ?::uuid",
			(rs, rowNum) -> new Pendent(rs.getString("codi_hash"), rs.getTimestamp("caducitat").toInstant(), rs.getInt("intents_fallits")),
			usuariId).stream().findFirst();
	}

	@Override
	public void desar(String usuariId, Pendent pendent) {
		jdbcTemplate.update(
			"INSERT INTO codis_recuperacio (usuari_id, codi_hash, caducitat, intents_fallits) VALUES (?::uuid, ?, ?, ?) "
				+ "ON CONFLICT (usuari_id) DO UPDATE SET codi_hash = EXCLUDED.codi_hash, caducitat = EXCLUDED.caducitat, intents_fallits = EXCLUDED.intents_fallits",
			usuariId, pendent.codiHash(), Timestamp.from(pendent.caducitat()), pendent.intentsFallits());
	}

	@Override
	public void esborrar(String usuariId) {
		jdbcTemplate.update("DELETE FROM codis_recuperacio WHERE usuari_id = ?::uuid", usuariId);
	}

	@Override
	public void netejarCaducats(Instant ara) {
		jdbcTemplate.update("DELETE FROM codis_recuperacio WHERE caducitat < ?", Timestamp.from(ara));
	}
}
