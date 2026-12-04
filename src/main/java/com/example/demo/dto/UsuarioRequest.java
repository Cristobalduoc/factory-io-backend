package com.example.demo.dto;

import com.example.demo.models.Rol;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotNull Rol rol) {
}
