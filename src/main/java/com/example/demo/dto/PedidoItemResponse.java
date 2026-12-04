package com.example.demo.dto;

import java.math.BigDecimal;

public record PedidoItemResponse(
        Long productoId,
        String productoNombre,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal) {
}
