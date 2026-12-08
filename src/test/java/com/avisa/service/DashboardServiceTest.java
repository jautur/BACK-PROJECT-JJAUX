package com.avisa.service;

import com.avisa.dto.DashboardResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private InMemoryCatalog catalog;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    @DisplayName("Obtenir dashboard consolidat")
    void haDObtenirDashboard() {
        DashboardResponse mockDashboard = new DashboardResponse(5, 10, 20, List.of(), List.of(), List.of());
        when(catalog.dashboard(null, false)).thenReturn(mockDashboard);

        DashboardResponse resp = dashboardService.getDashboard(null, false);
        assertThat(resp).isNotNull();
        assertThat(resp.openTasks()).isEqualTo(5);
        assertThat(resp.activeOffers()).isEqualTo(10);
        assertThat(resp.completedProjects()).isEqualTo(20);
    }

    @Test
    @DisplayName("El servei passa a la base qui pregunta i si és administrador: el filtre de tasques es fa amb WHERE")
    void elFiltreEsFaAlCatalog() {
        DashboardResponse admin = new DashboardResponse(1, 2, 3, List.of(), List.of(), List.of());
        DashboardResponse client = new DashboardResponse(1, 2, 3, List.of(), List.of(), List.of());
        when(catalog.dashboard("u-9", true)).thenReturn(admin);
        when(catalog.dashboard("u-1", false)).thenReturn(client);

        assertThat(dashboardService.getDashboard("u-9", true)).isSameAs(admin);
        assertThat(dashboardService.getDashboard("u-1", false)).isSameAs(client);
    }
}
