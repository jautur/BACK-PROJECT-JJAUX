package com.avisa.service;

import java.time.Instant;
import java.util.Optional;

/** On es guarden els codis de recuperació de contrasenya pendents. En producció és la base de dades. */
interface MagatzemCodis {

	/** Codi pendent d'un usuari. Només en conservem el resum, mai el codi en clar. */
	record Pendent(String codiHash, Instant caducitat, int intentsFallits) {}

	Optional<Pendent> trobar(String usuariId);

	/** Desa el codi pendent de l'usuari, substituint-ne l'anterior si en té. */
	void desar(String usuariId, Pendent pendent);

	void esborrar(String usuariId);

	void netejarCaducats(Instant ara);
}
