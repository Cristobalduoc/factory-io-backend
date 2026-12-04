package com.example.demo.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.UsuarioRequest;
import com.example.demo.dto.UsuarioRolRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.dto.RegistroClienteRequest;
import com.example.demo.models.Rol;
import com.example.demo.models.Usuario;
import com.example.demo.repositories.UsuarioRepository;

import jakarta.persistence.EntityNotFoundException;
@Service
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResponse> obtenerTodos() {
        return usuarios.findAll().stream().map(this::respuesta).toList();
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {
        if (request.rol() == Rol.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Solo puede existir el administrador inicial");
        }

        return respuesta(guardarUsuario(
                request.username(),
                request.password(),
                request.rol()));
    }

    @Transactional
    public UsuarioResponse registrarCliente(RegistroClienteRequest request) {
        String username = request.username().trim();
        if (username.length() < 3) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de usuario debe tener al menos 3 caracteres");
        }

        return respuesta(guardarUsuario(username, request.password(), Rol.CLIENTE));
    }

    private Usuario guardarUsuario(String username, String password, Rol rol) {
        String usernameNormalizado = username.trim();
        if (usuarios.existsByUsername(usernameNormalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya existe");
        }

        Usuario usuario = new Usuario(
                usernameNormalizado,
                passwordEncoder.encode(password),
                rol);
        return usuarios.save(usuario);
    }

    @Transactional
    public UsuarioResponse actualizarRol(Long id, UsuarioRolRequest request, String actor) {
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No existe el usuario con id " + id));
        if (usuario.getUsername().equals(actor)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "No puedes cambiar tu propio rol");
        }
        if (request.rol() == Rol.ADMIN && usuario.getRol() != Rol.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "No se pueden crear administradores adicionales");
        }
        if (usuario.getRol() == Rol.ADMIN && request.rol() != Rol.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "No se puede cambiar el rol de una cuenta ADMIN");
        }

        usuario.actualizarRol(request.rol());
        return respuesta(usuario);
    }

    private UsuarioResponse respuesta(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getUsername(), usuario.getRol());
    }
}
