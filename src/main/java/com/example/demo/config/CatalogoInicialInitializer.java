package com.example.demo.config;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.models.Categoria;
import com.example.demo.models.Producto;
import com.example.demo.repositories.CategoriaRepository;
import com.example.demo.repositories.ProductoRepository;

@Component
@ConditionalOnProperty(name = "factory.catalog.seed", havingValue = "true", matchIfMissing = true)
public class CatalogoInicialInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CatalogoInicialInitializer.class);
    private static final String IMAGEN_GPU = "/images/products/gpu.jpg";
    private static final String IMAGEN_CPU = "/images/products/cpu.jpg";
    private static final String IMAGEN_MONITOR = "/images/products/monitor.jpg";
    private static final String IMAGEN_RAM = "/images/products/ram.jpg";
    private static final String IMAGEN_SSD = "/images/products/ssd.jpg";
    private static final String IMAGEN_TECLADO = "/images/products/keyboard.jpg";
    private static final String IMAGEN_MOUSE = "/images/products/mouse.jpg";
    private static final Map<String, String> IMAGENES_CATALOGO_DEMO = Map.ofEntries(
            Map.entry("GeForce RTX 4070 SUPER 12 GB", IMAGEN_GPU),
            Map.entry("Radeon RX 7800 XT 16 GB", IMAGEN_GPU),
            Map.entry("AMD Ryzen 7 7800X3D", IMAGEN_CPU),
            Map.entry("Intel Core i5-14600KF", IMAGEN_CPU),
            Map.entry("Monitor 27 pulgadas QHD 165 Hz", IMAGEN_MONITOR),
            Map.entry("Monitor 24 pulgadas Full HD 100 Hz", IMAGEN_MONITOR),
            Map.entry("Kit DDR5 32 GB 6000 MHz", IMAGEN_RAM),
            Map.entry("Kit DDR4 16 GB 3200 MHz", IMAGEN_RAM),
            Map.entry("SSD NVMe 1 TB PCIe 4.0", IMAGEN_SSD),
            Map.entry("SSD NVMe 2 TB PCIe 4.0", IMAGEN_SSD),
            Map.entry("Teclado mecánico TKL RGB", IMAGEN_TECLADO),
            Map.entry("Mouse gamer 16000 DPI", IMAGEN_MOUSE));
    private static final Map<String, String> IMAGENES_PRODUCTOS_ANTIGUOS = Map.of(
            "GPU Factory", IMAGEN_GPU,
            "Procesador Factory", IMAGEN_CPU,
            "Monitor Factory", IMAGEN_MONITOR);
    private static final List<String> IMAGENES_REMOTAS_ANTERIORES = List.of(
            "https://images.unsplash.com/photo-1591488320449-011701bb6704",
            "https://images.unsplash.com/photo-1555617981-dac3880eac6e",
            "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf",
            "https://images.unsplash.com/photo-1542978709-19c95dc3bc7e",
            "https://images.unsplash.com/photo-1760623227551-2eae8f9cb675",
            "https://images.unsplash.com/photo-1587829741301-dc798b83add3",
            "https://images.unsplash.com/photo-1605773527852-c546a8584ea3");

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CatalogoInicialInitializer(
            CategoriaRepository categorias,
            ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Categoria tarjetas = obtenerOCrearCategoria(
                "Tarjetas gráficas", "GPU para juegos y creación de contenido");
        Categoria procesadores = obtenerOCrearCategoria(
                "Procesadores", "CPU para equipos de escritorio");
        Categoria monitores = obtenerOCrearCategoria(
                "Monitores", "Pantallas para trabajo y gaming");
        Categoria memorias = obtenerOCrearCategoria(
                "Memorias RAM", "Memoria para equipos compatibles");
        Categoria almacenamiento = obtenerOCrearCategoria(
                "Almacenamiento", "Unidades SSD para computadores");
        Categoria perifericos = obtenerOCrearCategoria(
                "Periféricos", "Accesorios para el computador");

        List<Producto> catalogo = List.of(
                producto("GeForce RTX 4070 SUPER 12 GB", "Tarjeta gráfica para gaming y creación de contenido.",
                        "699990", 8, tarjetas, IMAGEN_GPU),
                producto("Radeon RX 7800 XT 16 GB", "Tarjeta gráfica con 16 GB de memoria de video.",
                        "649990", 6, tarjetas, IMAGEN_GPU),
                producto("AMD Ryzen 7 7800X3D", "Procesador de 8 núcleos para equipos de alto rendimiento.",
                        "489990", 9, procesadores, IMAGEN_CPU),
                producto("Intel Core i5-14600KF", "Procesador de escritorio para gaming y productividad.",
                        "379990", 10, procesadores, IMAGEN_CPU),
                producto("Monitor 27 pulgadas QHD 165 Hz", "Pantalla QHD de alta frecuencia de actualización.",
                        "279990", 12, monitores, IMAGEN_MONITOR),
                producto("Monitor 24 pulgadas Full HD 100 Hz", "Pantalla Full HD para uso diario y gaming.",
                        "119990", 18, monitores, IMAGEN_MONITOR),
                producto("Kit DDR5 32 GB 6000 MHz", "Memoria de escritorio en kit de 2 módulos de 16 GB.",
                        "129990", 12, memorias, IMAGEN_RAM),
                producto("Kit DDR4 16 GB 3200 MHz", "Memoria de escritorio en kit de 2 módulos de 8 GB.",
                        "49990", 16, memorias, IMAGEN_RAM),
                producto("SSD NVMe 1 TB PCIe 4.0", "Unidad de estado sólido M.2 para almacenamiento rápido.",
                        "84990", 20, almacenamiento, IMAGEN_SSD),
                producto("SSD NVMe 2 TB PCIe 4.0", "Unidad M.2 de alta capacidad para aplicaciones y juegos.",
                        "159990", 10, almacenamiento, IMAGEN_SSD),
                producto("Teclado mecánico TKL RGB", "Teclado compacto con iluminación RGB.",
                        "59990", 14, perifericos, IMAGEN_TECLADO),
                producto("Mouse gamer 16000 DPI", "Mouse óptico con sensibilidad ajustable.",
                        "34990", 20, perifericos, IMAGEN_MOUSE));

        List<Producto> productosNuevos = catalogo.stream()
                .filter(producto -> !productos.existsByNombreIgnoreCase(producto.getNombre()))
                .toList();
        productos.saveAll(productosNuevos);
        migrarImagenesDelCatalogoAnterior();
        log.info("Catálogo de demostración actualizado: {} productos agregados; {} productos totales",
                productosNuevos.size(), productos.count());
    }

    private void migrarImagenesDelCatalogoAnterior() {
        int imagenesMigradas = 0;
        for (Producto producto : productos.findAll()) {
            String rutaLocal = IMAGENES_CATALOGO_DEMO.getOrDefault(
                    producto.getNombre(),
                    IMAGENES_PRODUCTOS_ANTIGUOS.get(producto.getNombre()));
            String imagenActual = producto.getImagenUrl();
            boolean imagenAnterior = imagenActual != null
                    && IMAGENES_REMOTAS_ANTERIORES.stream().anyMatch(imagenActual::startsWith);
            if (rutaLocal != null
                    && (imagenActual == null || imagenActual.isBlank() || imagenAnterior)
                    && !rutaLocal.equals(imagenActual)) {
                producto.setImagenUrl(rutaLocal);
                imagenesMigradas++;
            }
        }
        if (imagenesMigradas > 0) {
            productos.flush();
            log.info("Se migraron {} imágenes del catálogo de demostración a archivos locales", imagenesMigradas);
        }
    }

    private Categoria obtenerOCrearCategoria(String nombre, String descripcion) {
        return categorias.findByNombreIgnoreCase(nombre)
                .orElseGet(() -> categorias.save(new Categoria(nombre, descripcion)));
    }

    private Producto producto(
            String nombre,
            String descripcion,
            String precio,
            int stock,
            Categoria categoria,
            String imagenUrl) {
        Producto producto = new Producto(
                nombre,
                descripcion,
                new BigDecimal(precio),
                stock,
                imagenUrl);
        producto.setCategoria(categoria);
        return producto;
    }
}
