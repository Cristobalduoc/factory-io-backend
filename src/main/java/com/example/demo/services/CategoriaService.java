package com.example.demo.services;

import com.example.demo.dto.CategoriaRequest;
import com.example.demo.dto.CategoriaResponse;
import com.example.demo.models.Categoria;
import com.example.demo.repositories.CategoriaRepository;
import com.example.demo.repositories.ProductoRepository;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoriaService {
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    public List<CategoriaResponse> obtenerTodas() {
        return categorias.findAll().stream().map(this::respuesta).toList();
    }

    public CategoriaResponse obtenerPorId(Long id) {
        return respuesta(buscar(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        validarNombreUnico(request.nombre(), null);
        return respuesta(categorias.save(new Categoria(
                request.nombre().trim(), normalizarDescripcion(request.descripcion()))));
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscar(id);
        validarNombreUnico(request.nombre(), id);
        categoria.actualizar(request.nombre().trim(), normalizarDescripcion(request.descripcion()));
        return respuesta(categoria);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);
        if (productos.existsByCategoria_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "No se puede eliminar una categoria con productos asociados");
        }
        categorias.delete(categoria);
    }

    private Categoria buscar(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Categoria inexistente con id " + id));
    }

    private void validarNombreUnico(String nombre, Long id) {
        boolean existe = id == null
                ? categorias.existsByNombreIgnoreCase(nombre.trim())
                : categorias.existsByNombreIgnoreCaseAndIdNot(nombre.trim(), id);
        if (existe) {
            throw new IllegalArgumentException("Ya existe una categoria con ese nombre");
        }
    }

    private String normalizarDescripcion(String descripcion) {
        return descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
    }

    private CategoriaResponse respuesta(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre(), categoria.getDescripcion());
    }
}
