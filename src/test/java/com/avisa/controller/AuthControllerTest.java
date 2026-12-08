package com.avisa.controller;

import com.avisa.dto.DemanaRecuperacioRequest;
import com.avisa.dto.LoginRequest;
import com.avisa.dto.RecuperacioResponse;
import com.avisa.dto.RegisterRequest;
import com.avisa.model.Usuari;
import com.avisa.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController).setControllerAdvice(new com.avisa.config.GlobalExceptionHandler()).build();
    }

    @Test
    @DisplayName("GET /api/auth/me retorna l'usuari del token")
    void haDeRetornarUsuariMe() throws Exception {
        Usuari u = new Usuari("u-1", "Joan", "joan@test.com", "client", null, null);
        when(authService.usuariActual("u-1")).thenReturn(Optional.of(u));

        mockMvc.perform(get("/api/auth/me").principal(() -> "u-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Joan"));
    }

    @Test
    @DisplayName("GET /api/auth/me demana sessió")
    void meDemanaSessio() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/auth/canviar-contrasenya: la pròpia exigeix l'actual; un admin canvia la d'un altre sense ella")
    void canviarContrasenyaPermesa() throws Exception {
        when(authService.resoldreId("u-1")).thenReturn("u-1");
        mockMvc.perform(post("/api/auth/canviar-contrasenya").principal(JwtDeProva.sessio("u-1", "CLIENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u-1\",\"currentPassword\":\"actual1\",\"newPassword\":\"novaClau1\"}"))
            .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/canviar-contrasenya").principal(JwtDeProva.sessio("u-admin", "ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u-1\",\"newPassword\":\"novaClau1\"}"))
            .andExpect(status().isOk());
        verify(authService).changePassword("u-1", "actual1", "novaClau1");
        verify(authService).changePasswordAsAdmin("u-1", "novaClau1");
    }

    @Test
    @DisplayName("POST /api/auth/canviar-contrasenya: un admin que canvia la seua pròpia també ha d'enviar l'actual")
    void adminCanviaLaSevaPropia() throws Exception {
        when(authService.resoldreId("u-admin")).thenReturn("u-admin");
        mockMvc.perform(post("/api/auth/canviar-contrasenya").principal(JwtDeProva.sessio("u-admin", "ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u-admin\",\"currentPassword\":\"actual1\",\"newPassword\":\"novaClau1\"}"))
            .andExpect(status().isOk());
        verify(authService).changePassword("u-admin", "actual1", "novaClau1");
        verify(authService, never()).changePasswordAsAdmin(any(), any());
    }

    @Test
    @DisplayName("POST /api/auth/canviar-contrasenya: un admin identificat pel seu correu continua sent ell mateix")
    void adminAmbElSeuCorreuComAUserId() throws Exception {
        when(authService.resoldreId("admin@test.com")).thenReturn("u-admin");
        mockMvc.perform(post("/api/auth/canviar-contrasenya").principal(JwtDeProva.sessio("u-admin", "ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"admin@test.com\",\"newPassword\":\"novaClau1\"}"))
            .andExpect(status().isOk());
        verify(authService).changePassword("u-admin", null, "novaClau1");
        verify(authService, never()).changePasswordAsAdmin(any(), any());
    }

    @Test
    @DisplayName("POST /api/auth/canviar-contrasenya no permet canviar la d'un altre")
    void canviarContrasenyaAliena() throws Exception {
        mockMvc.perform(post("/api/auth/canviar-contrasenya").principal(JwtDeProva.sessio("u-2", "CLIENT"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":\"u-1\",\"newPassword\":\"novaClau1\"}"))
            .andExpect(status().isForbidden());
        verify(authService, never()).changePassword(any(), any(), any());
        verify(authService, never()).changePasswordAsAdmin(any(), any());
    }

    @Test
    @DisplayName("POST /api/auth/login retorna 200 amb usuari autenticat")
    void haDeFerLoginOk() throws Exception {
        LoginRequest req = new LoginRequest("joan@test.com", "secret123");
        Usuari u = new Usuari("u-1", "Joan", "joan@test.com", "client", null, null).withToken("token-test");
        when(authService.login(any())).thenReturn(Optional.of(u));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-test"));
    }

    @Test
    @DisplayName("POST /api/auth/login retorna 401 si les credencials són incorrectes")
    void haDeRetornar401LoginIncorrecte() throws Exception {
        LoginRequest req = new LoginRequest("erroni@test.com", "wrong");
        when(authService.login(any())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/auth/demanar-recuperacio retorna 200 sense el codi ni el correu")
    void haDeRetornarRecuperacioOk() throws Exception {
        DemanaRecuperacioRequest req = new DemanaRecuperacioRequest("joan@test.com");
        RecuperacioResponse resp = new RecuperacioResponse(true, "Si el compte existeix, s'ha generat un codi.");
        when(authService.sollicitarRecuperacio(any())).thenReturn(resp);

        mockMvc.perform(post("/api/auth/demanar-recuperacio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.codiDev").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }
}

