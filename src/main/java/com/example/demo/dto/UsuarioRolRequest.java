package com.example.demo.dto;

import com.example.demo.models.Rol;

import jakarta.validation.constraints.NotNull;

public record UsuarioRolRequest(@NotNull Rol rol) {
}
