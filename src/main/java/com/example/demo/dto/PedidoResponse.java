package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        LocalDateTime fecha,
        BigDecimal total,
        String estado,
        String cliente,
        List<PedidoItemResponse> items) {
}
