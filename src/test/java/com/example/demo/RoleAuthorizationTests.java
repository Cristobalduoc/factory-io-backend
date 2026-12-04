package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.demo.models.Categoria;
import com.example.demo.models.EstadoPedido;
import com.example.demo.models.Pedido;
import com.example.demo.models.Producto;
import com.example.demo.models.Rol;
import com.example.demo.models.Usuario;
import com.example.demo.repositories.CategoriaRepository;
import com.example.demo.repositories.PedidoRepository;
import com.example.demo.repositories.ProductoRepository;
import com.example.demo.repositories.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoleAuthorizationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private PedidoRepository pedidos;

    @Autowired
    private UsuarioRepository usuarios;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void catalogoSigueSiendoPublico() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void productoConImagenLocalLaConservaEnLaRespuestaApi() throws Exception {
        Categoria categoria = categorias.save(new Categoria(
                "Categoria-" + UUID.randomUUID(),
                "Categoria para validar imagen"));
        String imagenUrl = "/images/products/gpu.jpg";

        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"GPU con imagen\","
                                + "\"descripcion\":\"Imagen de referencia\","
                                + "\"precio\":1000,\"stock\":1,"
                                + "\"categoriaId\":" + categoria.getId() + ","
                                + "\"imagenUrl\":\"" + imagenUrl + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imagenUrl").value(imagenUrl));
    }

    @Test
    void escrituraSinAutenticacionDevuelve401() throws Exception {
        mockMvc.perform(post("/api/v1/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Sin permiso\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroPublicoCreaSoloClientesConPasswordProtegida() throws Exception {
        String username = "registro-" + UUID.randomUUID();
        String password = "clave-cliente-segura-123";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username
                                + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username
                                + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CLIENTE"));
    }

    @Test
    void registroPublicoRechazaUsuariosDuplicados() throws Exception {
        String username = "duplicate-" + UUID.randomUUID();
        String request = "{\"username\":\"" + username
                + "\",\"password\":\"clave-cliente-segura-123\"}";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clienteNoPuedeCrearCategorias() throws Exception {
        mockMvc.perform(post("/api/v1/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Categoria cliente\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "VENDEDOR")
    void vendedorNoPuedeModificarProductos() throws Exception {
        mockMvc.perform(put("/api/v1/productos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Producto\","
                                + "\"precio\":1000,\"stock\":1,\"categoriaId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administradorPuedeCrearCategoriaYGestionarUsuarios() throws Exception {
        String nombreCategoria = "Categoria-" + UUID.randomUUID();
        String username = "usuario-" + UUID.randomUUID();
        String password = "clave-de-prueba-segura";
        mockMvc.perform(post("/api/v1/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombreCategoria + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username
                                + "\",\"password\":\"" + password + "\","
                                + "\"rol\":\"CLIENTE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CLIENTE"));
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clienteNoPuedeListarUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alumno", roles = "CLIENTE")
    void clienteCreaPedidoAsociadoYConsultaSuHistorial() throws Exception {
        Producto producto = productos.save(new Producto(
                "Producto-" + UUID.randomUUID(),
                "Producto de prueba",
                new BigDecimal("1250"),
                5));

        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productoId\":" + producto.getId()
                                + ",\"cantidad\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.cliente").value("alumno"))
                .andExpect(jsonPath("$.items[0].productoNombre").value(producto.getNombre()))
                .andExpect(jsonPath("$.items[0].subtotal").value(2500));

        mockMvc.perform(get("/api/v1/pedidos/mis-pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cliente").value("alumno"))
                .andExpect(jsonPath("$[0].items[0].productoId").value(producto.getId()));
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clienteNoPuedeConsultarLaListaGlobalDePedidos() throws Exception {
        mockMvc.perform(get("/api/v1/pedidos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "VENDEDOR")
    void vendedorPuedeConsultarLaListaGlobalDePedidos() throws Exception {
        mockMvc.perform(get("/api/v1/pedidos"))
                .andExpect(status().isOk());
    }

    @Test
    void vendedorAvanzaElEstadoDelPedidoHastaEntregado() throws Exception {
        Long pedidoId = crearPedidoParaGestion();

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("vendedor").roles("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PREPARACION"));

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("vendedor").roles("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADO"));

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("vendedor").roles("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_TRANSITO"));

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("vendedor").roles("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADO"));

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("vendedor").roles("VENDEDOR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(
                        "El pedido ya fue entregado y no puede avanzar"));
    }

    @Test
    void administradorPuedeAvanzarElEstadoYClienteNo() throws Exception {
        Long pedidoId = crearPedidoParaGestion();

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("alumno").roles("CLIENTE")))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/pedidos/" + pedidoId + "/estado")
                        .with(user("admin-operator").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PREPARACION"));
    }

    @Test
    void pedidoAntiguoConfirmadoPuedeContinuarElFlujo() throws Exception {
        Pedido pedidoAnterior = new Pedido();
        pedidoAnterior.setEstado(EstadoPedido.CONFIRMADO);
        Pedido guardado = pedidos.save(pedidoAnterior);

        mockMvc.perform(patch("/api/v1/pedidos/" + guardado.getId() + "/estado")
                        .with(user("vendedor").roles("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PREPARACION"));
    }

    @Test
    void productoIncluidoEnPedidoNoSePuedeEliminar() throws Exception {
        Producto producto = productos.save(new Producto(
                "Producto-" + UUID.randomUUID(),
                "Producto con pedido asociado",
                new BigDecimal("900"),
                3));

        mockMvc.perform(post("/api/v1/pedidos")
                        .with(user("alumno").roles("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productoId\":" + producto.getId()
                                + ",\"cantidad\":1}]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/productos/" + producto.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    void administradorPuedeCambiarElRolDeOtroUsuario() throws Exception {
        Usuario usuario = usuarios.save(new Usuario(
                "rol-" + UUID.randomUUID(),
                "hash-de-prueba",
                Rol.CLIENTE));

        mockMvc.perform(put("/api/v1/usuarios/" + usuario.getId() + "/rol")
                        .with(user("admin-operator").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"VENDEDOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(usuario.getUsername()))
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administradorNoPuedeCrearOtraCuentaAdmin() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin-extra-" + UUID.randomUUID()
                                + "\",\"password\":\"clave-de-prueba-segura\","
                                + "\"rol\":\"ADMIN\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void administradorNoPuedePromoverUnUsuarioAOtroAdmin() throws Exception {
        Usuario usuario = usuarios.save(new Usuario(
                "promocion-" + UUID.randomUUID(),
                "hash-de-prueba",
                Rol.CLIENTE));

        mockMvc.perform(put("/api/v1/usuarios/" + usuario.getId() + "/rol")
                        .with(user("admin-operator").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"ADMIN\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void administradorNoPuedeCambiarSuPropioRol() throws Exception {
        Usuario administrador = usuarios.save(new Usuario(
                "admin-" + UUID.randomUUID(),
                "hash-de-prueba",
                Rol.ADMIN));

        mockMvc.perform(put("/api/v1/usuarios/" + administrador.getId() + "/rol")
                        .with(user(administrador.getUsername()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"CLIENTE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void administradorNoPuedeCambiarElRolDeOtroAdministrador() throws Exception {
        Usuario otroAdministrador = usuarios.save(new Usuario(
                "admin-" + UUID.randomUUID(),
                "hash-de-prueba",
                Rol.ADMIN));

        mockMvc.perform(put("/api/v1/usuarios/" + otroAdministrador.getId() + "/rol")
                        .with(user("admin-operator").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"VENDEDOR\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clienteNoPuedeCambiarRoles() throws Exception {
        mockMvc.perform(put("/api/v1/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    private Long crearPedidoParaGestion() throws Exception {
        Producto producto = productos.save(new Producto(
                "Pedido-" + UUID.randomUUID(),
                "Producto de prueba",
                new BigDecimal("1000"),
                5));

        MvcResult resultado = mockMvc.perform(post("/api/v1/pedidos")
                        .with(user("alumno").roles("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productoId\":" + producto.getId()
                                + ",\"cantidad\":1}]}"))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(resultado.getResponse().getContentAsString())
                .get("id").asLong();
    }
}
