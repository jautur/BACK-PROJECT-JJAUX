package com.avisa.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Magatzem d'intents fallits per als tests unitaris: sense base de dades. */
class MagatzemIntentsEnMemoria implements MagatzemIntents {

	final Map<String, Estat> estats = new HashMap<>();

	@Override
	public Optional<Estat> trobar(String clau) {
		return Optional.ofNullable(estats.get(clau));
	}

	@Override
	public void desar(String clau, Estat estat) {
		estats.put(clau, estat);
	}

	@Override
	public void esborrar(String clau) {
		estats.remove(clau);
	}

	@Override
	public void netejarCaducats(Instant limitFinestra, Instant ara) {
		estats.values().removeIf(e -> e.primeraFallada().isBefore(limitFinestra)
			&& (e.bloquejatFins() == null || !e.bloquejatFins().isAfter(ara)));
	}
}
