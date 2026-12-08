package com.avisa.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Límit d'intents fallits de login per compte: 5 fallades en 15 minuts bloquegen aquell compte 15 minuts.
 *
 * Es compta per l'identificador que s'escriu (correu o usuari), existisca o no el compte, perquè la resposta
 * no delate quins comptes hi ha. No es compta per IP: darrere el proxy del front totes les peticions arriben
 * des de la mateixa adreça i un límit per IP bloquejaria tothom alhora.
 * L'estat es guarda a la base de dades (taula intents_login): sobreviu als reinicis del backend.
 */
@Component
public class LimitIntentsLogin {

	static final int FALLADES_MAXIMES = 5;
	static final Duration FINESTRA = Duration.ofMinutes(15);
	static final Duration BLOQUEIG = Duration.ofMinutes(15);
	/** Longitud màxima de la clau guardada: un identificador més llarg es talla, no es rebutja. */
	private static final int LLARGADA_MAXIMA_CLAU = 255;

	private final Clock rellotge;
	private final MagatzemIntents magatzem;

	@Autowired
	public LimitIntentsLogin(MagatzemIntents magatzem) {
		this(Clock.systemUTC(), magatzem);
	}

	LimitIntentsLogin(Clock rellotge, MagatzemIntents magatzem) {
		this.rellotge = rellotge;
		this.magatzem = magatzem;
	}

	private static String clau(String identificador) {
		String clau = identificador == null ? "" : identificador.trim().toLowerCase(Locale.ROOT);
		return clau.length() > LLARGADA_MAXIMA_CLAU ? clau.substring(0, LLARGADA_MAXIMA_CLAU) : clau;
	}

	/** Minuts que falten perquè es desbloquege el compte, o 0 si no està bloquejat. */
	public synchronized long minutsBloquejat(String identificador) {
		Instant ara = rellotge.instant();
		return magatzem.trobar(clau(identificador))
			.filter(estat -> estat.bloquejatFins() != null && ara.isBefore(estat.bloquejatFins()))
			.map(estat -> Math.max(1, (Duration.between(ara, estat.bloquejatFins()).toSeconds() + 59) / 60))
			.orElse(0L);
	}

	public synchronized void fallada(String identificador) {
		Instant ara = rellotge.instant();
		String clau = clau(identificador);
		// Només les files que ja no afecten ningú: així la taula no creix amb identificadors inventats
		magatzem.netejarCaducats(ara.minus(FINESTRA), ara);
		Optional<MagatzemIntents.Estat> actual = magatzem.trobar(clau)
			.filter(estat -> !ara.isAfter(estat.primeraFallada().plus(FINESTRA))
				&& (estat.bloquejatFins() == null || ara.isBefore(estat.bloquejatFins())));
		int fallades = actual.map(MagatzemIntents.Estat::fallades).orElse(0) + 1;
		Instant primera = actual.map(MagatzemIntents.Estat::primeraFallada).orElse(ara);
		Instant bloquejatFins = fallades >= FALLADES_MAXIMES ? ara.plus(BLOQUEIG) : null;
		magatzem.desar(clau, new MagatzemIntents.Estat(fallades, primera, bloquejatFins));
	}

	public synchronized void exit(String identificador) {
		magatzem.esborrar(clau(identificador));
	}
}
