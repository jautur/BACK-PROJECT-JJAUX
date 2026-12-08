package com.avisa.service;

import java.time.Instant;
import java.util.Optional;

/** On es guarda l'estat dels intents fallits de login. En producció és la base de dades. */
interface MagatzemIntents {

	/** Intents fallits d'un compte; bloquejatFins és null si no està bloquejat. */
	record Estat(int fallades, Instant primeraFallada, Instant bloquejatFins) {}

	Optional<Estat> trobar(String clau);

	void desar(String clau, Estat estat);

	void esborrar(String clau);

	/** Elimina els comptadors que ja no afecten ningú: finestra passada i sense bloqueig vigent. */
	void netejarCaducats(Instant limitFinestra, Instant ara);
}
