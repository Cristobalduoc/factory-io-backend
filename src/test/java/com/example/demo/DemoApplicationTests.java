package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DemoApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void productosUsaRutaVersionada() throws Exception {
		mockMvc.perform(get("/api/v1/productos"))
				.andExpect(status().isOk());
	}

	@Test
	@WithMockUser
	void rutaSinVersionNoExiste() throws Exception {
		mockMvc.perform(get("/api/productos"))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void productoSeCreaAsociadoACategoria() throws Exception {
		String nombreCategoria = "Categoria-" + UUID.randomUUID();
		MvcResult categoriaResult = mockMvc.perform(post("/api/v1/categorias")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"" + nombreCategoria + "\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nombre").value(nombreCategoria))
				.andReturn();
		Matcher idMatcher = Pattern.compile("\"id\":(\\d+)")
				.matcher(categoriaResult.getResponse().getContentAsString());
		if (!idMatcher.find()) {
			throw new AssertionError("La respuesta de categoria no contiene un id");
		}
		long categoriaId = Long.parseLong(idMatcher.group(1));

		mockMvc.perform(post("/api/v1/productos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Producto de prueba\","
								+ "\"descripcion\":\"Componente de prueba\","
								+ "\"precio\":12000,\"stock\":3,"
								+ "\"categoriaId\":" + categoriaId + "}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.categoriaId").value(categoriaId))
				.andExpect(jsonPath("$.categoriaNombre").value(nombreCategoria));

		mockMvc.perform(delete("/api/v1/categorias/" + categoriaId))
				.andExpect(status().isConflict());
	}
}
