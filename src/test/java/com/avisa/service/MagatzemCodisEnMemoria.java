package com.avisa.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Magatzem de codis de recuperació per als tests unitaris: sense base de dades. */
class MagatzemCodisEnMemoria implements MagatzemCodis {

	final Map<String, Pendent> codis = new HashMap<>();

	@Override
	public Optional<Pendent> trobar(String usuariId) {
		return Optional.ofNullable(codis.get(usuariId));
	}

	@Override
	public void desar(String usuariId, Pendent pendent) {
		codis.put(usuariId, pendent);
	}

	@Override
	public void esborrar(String usuariId) {
		codis.remove(usuariId);
	}

	@Override
	public void netejarCaducats(Instant ara) {
		codis.values().removeIf(p -> p.caducitat().isBefore(ara));
	}
}
