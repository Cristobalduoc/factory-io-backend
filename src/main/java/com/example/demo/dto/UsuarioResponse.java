package com.example.demo.dto;

import com.example.demo.models.Rol;

public record UsuarioResponse(Long id, String username, Rol rol) {
}
