package com.avisa.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Els filtres de llistats es fan amb WHERE a la base de dades, no carregant la taula sencera i filtrant en Java.
 * Aquests tests comproven el resultat dels filtres amb dades reals.
 */
class FiltresSqlIT extends MercatIntegrationTest {

	@Test
	@DisplayName("Els usuaris per rol només porten el rol demanat, sense distingir majúscules, i el directori només els professionals")
	void usuarisPerRol() throws Exception {
		mvc.perform(getCom(admin, "/api/users/rol/professional"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(professional.toString()));
		mvc.perform(getCom(admin, "/api/users/rol/CLIENT"))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(client.toString()));
		mvc.perform(getCom(admin, "/api/users/rol/inexistent")).andExpect(jsonPath("$.length()").value(0));

		mvc.perform(getCom(client, "/api/professionals"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(professional.toString()));
	}

	@Test
	@DisplayName("Un no administrador només veu les tasques on participa, i el dashboard no li porta les d'altres")
	void tasquesIDashboardPrivats() throws Exception {
		UUID altreClient = usuari("CLIENT");
		UUID meua = tasca(publicacio("OFERTA", professional, "ACTIVA"), client, professional, "EN_CURS");
		tasca(publicacio("OFERTA", professional, "ACTIVA"), altreClient, professional, "FINALITZADA");

		mvc.perform(getCom(client, "/api/tasks"))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(meua.toString()));
		mvc.perform(getCom(professional, "/api/tasks")).andExpect(jsonPath("$.length()").value(2));
		mvc.perform(getCom(admin, "/api/tasks")).andExpect(jsonPath("$.length()").value(2));
		mvc.perform(getCom(usuari("CLIENT"), "/api/tasks")).andExpect(jsonPath("$.length()").value(0));

		mvc.perform(getCom(client, "/api/dashboard"))
			.andExpect(jsonPath("$.tasks.length()").value(1))
			.andExpect(jsonPath("$.completedProjects").value(1));
		mvc.perform(getCom(admin, "/api/dashboard"))
			.andExpect(jsonPath("$.tasks.length()").value(2))
			.andExpect(jsonPath("$.completedProjects").value(1));
	}

	@Test
	@DisplayName("Les tasques per categoria i les ofertes d'un professional (pel seu ID o pel seu nom) es filtren a la base")
	void categoriaIOfertesDelProfessional() throws Exception {
		UUID altrePro = usuari("PROFESSIONAL");
		UUID oferta = publicacio("OFERTA", professional, "ACTIVA");
		publicacio("OFERTA", altrePro, "ACTIVA");
		publicacio("OFERTA", professional, "RETIRADA");
		tasca(oferta, client, professional, "EN_CURS");
		jdbc.update("UPDATE publicacions SET categoria = 'Fusteria' WHERE id = ?", oferta);

		mvc.perform(getCom(admin, "/api/tasks/categoria/FUSTERIA"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1));
		mvc.perform(getCom(admin, "/api/tasks/categoria/Pintura")).andExpect(jsonPath("$.length()").value(0));

		mvc.perform(getCom(client, "/api/offers/professional/" + professional))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].professionalId").value(professional.toString()));
		jdbc.update("UPDATE usuaris SET nom = 'Fontaner' WHERE id = ?", professional);
		mvc.perform(getCom(client, "/api/offers/professional/FONTANER"))
			.andExpect(jsonPath("$.length()").value(1));
	}
}
