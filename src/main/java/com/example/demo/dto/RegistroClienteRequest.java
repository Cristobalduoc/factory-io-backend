package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroClienteRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Size(min = 12, max = 72) String password) {
}
