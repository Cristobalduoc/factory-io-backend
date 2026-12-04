package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Pruebas del flujo JWT de la Clase 5.
 *
 * <p>Reproducen las comprobaciones con curl de la guia:
 * sin token -&gt; 401, login -&gt; 200 con accessToken, con token -&gt; 200.
 *
 * <p>El perfil "test" usa H2 en memoria, de modo que las pruebas no dependen
 * de la base de datos MySQL de la aplicacion.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtAuthFlowTests {

    @Autowired
    private MockMvc mockMvc;

    private String accessToken;
    private Cookie refreshCookie;

    @BeforeEach
    void login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"alumno\",\"password\":\"cliente-test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.role").value("CLIENTE"))
                .andReturn();

        accessToken = accessTokenFrom(result.getResponse().getContentAsString());
        refreshCookie = result.getResponse().getCookie("factory_refresh");
        assertNotNull(refreshCookie);
        assertTrue(refreshCookie.isHttpOnly());
        assertEquals("/api/v1/auth", refreshCookie.getPath());
        assertTrue(result.getResponse().getHeader("Set-Cookie").contains("SameSite=Strict"));
    }

    /** Sin token: la ruta autenticada responde 401. */
    @Test
    void rutaProtegidaSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me"))
                .andExpect(status().isUnauthorized());
    }

    /** Credenciales incorrectas: la cadena de seguridad responde 401. */
    @Test
    void loginConCredencialesIncorrectasDevuelve401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"alumno\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    /** Con token valido: la ruta autenticada responde 200 con el subject del JWT. */
    @Test
    void rutaProtegidaConTokenDevuelve200() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alumno"))
                .andExpect(jsonPath("$.role").value("CLIENTE"));
    }

    @Test
    void tokenDeClienteNoPermiteGestionarCategorias() throws Exception {
        mockMvc.perform(post("/api/v1/categorias")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType("application/json")
                        .content("{\"nombre\":\"Categoria no autorizada\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenDeAdministradorPermiteGestionarCategorias() throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"admin\",\"password\":\"admin-test-password\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String marker = "\"accessToken\":\"";
        String adminToken = json.substring(json.indexOf(marker) + marker.length());
        adminToken = adminToken.substring(0, adminToken.indexOf('"'));

        mockMvc.perform(post("/api/v1/categorias")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json")
                        .content("{\"nombre\":\"Categoria-" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isCreated());
    }

    /** Token manipulado: la firma no valida y se responde 401. */
    @Test
    void tokenManipuladoDevuelve401() throws Exception {
        String[] partes = accessToken.split("\\.");
        partes[1] = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"sub\":\"atacante\",\"iss\":\"ecommerce-clase\"}".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + String.join(".", partes)))
                .andExpect(status().isUnauthorized());
    }

    /** Token sin el prefijo "Bearer " no autentica. */
    @Test
    void tokenSinPrefijoBearerDevuelve401() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", accessToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotaLaCookieYEmiteUnAccessTokenValido() throws Exception {
        String oldRefreshToken = refreshCookie.getValue();
        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.role").value("CLIENTE"))
                .andReturn();

        Cookie rotatedCookie = result.getResponse().getCookie("factory_refresh");
        assertNotNull(rotatedCookie);
        assertNotEquals(oldRefreshToken, rotatedCookie.getValue());

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer "
                                + accessTokenFrom(result.getResponse().getContentAsString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alumno"));
    }

    @Test
    void logoutRevocaElRefreshTokenYExpiraLaCookie() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/logout").cookie(refreshCookie))
                .andExpect(status().isNoContent())
                .andReturn();

        Cookie expiredCookie = result.getResponse().getCookie("factory_refresh");
        assertNotNull(expiredCookie);
        assertEquals(0, expiredCookie.getMaxAge());

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie))
                .andExpect(status().isUnauthorized());
    }

    private String accessTokenFrom(String json) {
        String marker = "\"accessToken\":\"";
        String value = json.substring(json.indexOf(marker) + marker.length());
        return value.substring(0, value.indexOf('"'));
    }
}
