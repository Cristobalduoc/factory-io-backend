package com.example.demo.models;

import java.util.Optional;

public enum EstadoPedido {
    RECIBIDO,
    EN_PREPARACION,
    ENVIADO,
    EN_TRANSITO,
    ENTREGADO,
    CONFIRMADO;

    public Optional<EstadoPedido> siguiente() {
        return switch (this) {
            case RECIBIDO, CONFIRMADO -> Optional.of(EN_PREPARACION);
            case EN_PREPARACION -> Optional.of(ENVIADO);
            case ENVIADO -> Optional.of(EN_TRANSITO);
            case EN_TRANSITO -> Optional.of(ENTREGADO);
            case ENTREGADO -> Optional.empty();
        };
    }
}
