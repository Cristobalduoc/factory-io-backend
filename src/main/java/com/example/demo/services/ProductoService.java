package com.example.demo.services;

import com.example.demo.dto.ProductoRequest;
import com.example.demo.dto.ProductoResponse;
import com.example.demo.models.Categoria;
import com.example.demo.models.Producto;
import com.example.demo.repositories.CategoriaRepository;
import com.example.demo.repositories.DetallePedidoRepository;
import com.example.demo.repositories.ProductoRepository;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductoService {
    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final DetallePedidoRepository detalles;

    public ProductoService(
            ProductoRepository productos,
            CategoriaRepository categorias,
            DetallePedidoRepository detalles) {
        this.productos = productos;
        this.categorias = categorias;
        this.detalles = detalles;
    }

    public List<ProductoResponse> obtenerTodos() {
        return productos.findAll().stream().map(this::respuesta).toList();
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Categoria categoria = buscarCategoria(request.categoriaId());
        Producto producto = new Producto(
                request.nombre().trim(),
                normalizarDescripcion(request.descripcion()),
                request.precio(),
                request.stock(),
                normalizarImagenUrl(request.imagenUrl()));
        producto.setCategoria(categoria);
        return respuesta(productos.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = buscarProducto(id);
        Categoria categoria = buscarCategoria(request.categoriaId());
        producto.actualizar(
                request.nombre().trim(),
                normalizarDescripcion(request.descripcion()),
                request.precio(),
                request.stock(),
                categoria,
                normalizarImagenUrl(request.imagenUrl()));
        return respuesta(producto);
    }

    public ProductoResponse obtenerPorId(Long id) {
        return respuesta(buscarProducto(id));
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscarProducto(id);
        if (detalles.existsByProducto_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar un producto que forma parte de un pedido");
        }
        productos.delete(producto);
    }

    private Producto buscarProducto(Long id) {
        return productos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Producto inexistente con id " + id));
    }

    private Categoria buscarCategoria(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Categoria inexistente con id " + id));
    }

    private String normalizarDescripcion(String descripcion) {
        return descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
    }

    private String normalizarImagenUrl(String imagenUrl) {
        return imagenUrl == null || imagenUrl.isBlank() ? null : imagenUrl.trim();
    }

    private ProductoResponse respuesta(Producto producto) {
        Categoria categoria = producto.getCategoria();
        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getPrecio(),
                producto.getStock(),
                categoria == null ? null : categoria.getId(),
                categoria == null ? null : categoria.getNombre(),
                producto.getImagenUrl());
    }
}