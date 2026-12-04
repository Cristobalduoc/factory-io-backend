package com.example.demo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductoRequest(
        @NotBlank @Size(max = 255) String nombre,
        @Size(max = 255) String descripcion,
        @NotNull @DecimalMin("0.01") BigDecimal precio,
        @NotNull @Positive Integer stock,
        @NotNull @Positive Long categoriaId,
        @Size(max = 2048)
        @Pattern(regexp = "^(https://\\S+|/images/products/[A-Za-z0-9._-]+)$")
        String imagenUrl) {
}
