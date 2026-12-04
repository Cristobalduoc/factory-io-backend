package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import com.example.demo.config.CatalogoInicialInitializer;
import com.example.demo.models.Categoria;
import com.example.demo.models.Producto;
import com.example.demo.repositories.CategoriaRepository;
import com.example.demo.repositories.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "factory.catalog.seed=true",
        "spring.datasource.url=jdbc:h2:mem:catalogoseedtest;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class CatalogoInicialInitializerTests {
    @Autowired
    private CatalogoInicialInitializer initializer;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private ProductoRepository productos;

    @Test
    void agregaCatalogoFaltanteSinEliminarProductosExistentes() {
        assertEquals(6, categorias.count());
        assertEquals(12, productos.count());
        assertTrue(productos.findAll().stream()
                .allMatch(producto -> producto.getImagenUrl() != null
                        && producto.getImagenUrl().startsWith("/images/products/")));

        ApplicationArguments args = new DefaultApplicationArguments(new String[0]);
        initializer.run(args);

        assertEquals(6, categorias.count());
        assertEquals(12, productos.count());

        Producto productoAntiguo = productos.findAll().stream()
                .filter(producto -> producto.getNombre().equals("GeForce RTX 4070 SUPER 12 GB"))
                .findFirst()
                .orElseThrow();
        productoAntiguo.setImagenUrl(
                "https://images.unsplash.com/photo-1591488320449-011701bb6704?auto=format&fit=crop&w=800&q=80");
        productos.save(productoAntiguo);
        initializer.run(args);

        assertEquals("/images/products/gpu.jpg", productos.findAll().stream()
                .filter(producto -> producto.getNombre().equals("GeForce RTX 4070 SUPER 12 GB"))
                .findFirst()
                .orElseThrow()
                .getImagenUrl());
        assertEquals(12, productos.count());

        productos.deleteAllInBatch();
        Categoria categoriaGpu = categorias.findByNombreIgnoreCase("Tarjetas gráficas").orElseThrow();
        Categoria categoriaCpu = categorias.findByNombreIgnoreCase("Procesadores").orElseThrow();
        Categoria categoriaMonitor = categorias.findByNombreIgnoreCase("Monitores").orElseThrow();
        Producto gpuAnterior = productoAnterior("GPU Factory", "599990", 5, categoriaGpu);
        Producto cpuAnterior = productoAnterior("Procesador Factory", "329990", 6, categoriaCpu);
        Producto monitorAnterior = productoAnterior("Monitor Factory", "219990", 2, categoriaMonitor);
        productos.saveAll(List.of(gpuAnterior, cpuAnterior, monitorAnterior));
        Long gpuAnteriorId = gpuAnterior.getId();

        initializer.run(args);

        Producto gpuConservada = productos.findById(gpuAnteriorId).orElseThrow();
        assertEquals(15, productos.count());
        assertEquals("GPU Factory", gpuConservada.getNombre());
        assertEquals(new BigDecimal("599990.00"), gpuConservada.getPrecio());
        assertEquals(5, gpuConservada.getStock());
        assertEquals("/images/products/gpu.jpg", gpuConservada.getImagenUrl());
        assertEquals("/images/products/cpu.jpg", productos.findAll().stream()
                .filter(producto -> producto.getNombre().equals("Procesador Factory"))
                .findFirst()
                .orElseThrow()
                .getImagenUrl());
        assertEquals("/images/products/monitor.jpg", productos.findAll().stream()
                .filter(producto -> producto.getNombre().equals("Monitor Factory"))
                .findFirst()
                .orElseThrow()
                .getImagenUrl());

        initializer.run(args);
        assertEquals(15, productos.count());
        assertEquals(6, categorias.count());
    }

    private Producto productoAnterior(String nombre, String precio, int stock, Categoria categoria) {
        Producto producto = new Producto(
                nombre,
                "Producto existente",
                new BigDecimal(precio),
                stock);
        producto.setCategoria(categoria);
        return producto;
    }
}
