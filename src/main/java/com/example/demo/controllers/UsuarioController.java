package com.example.demo.controllers;

import java.util.List;
import java.util.Map;

import com.example.demo.dto.UsuarioRequest;
import com.example.demo.dto.UsuarioRolRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.services.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {
    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    List<UsuarioResponse> listar() {
        return usuarioService.obtenerTodos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) {
        return usuarioService.crear(request);
    }

    @PutMapping("/{id}/rol")
    UsuarioResponse actualizarRol(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRolRequest request,
            Authentication authentication) {
        return usuarioService.actualizarRol(id, request, authentication.getName());
    }

    @GetMapping("/me")
    Map<String, String> me(@AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || roles.isEmpty()) {
            throw new IllegalStateException("El token no contiene un rol asignado");
        }
        return Map.of(
                "username", jwt.getSubject(),
                "role", roles.get(0).replaceFirst("^ROLE_", ""));
    }
}
