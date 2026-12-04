package com.example.demo.repositories;

import com.example.demo.models.Pedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    @EntityGraph(attributePaths = "cliente")
    List<Pedido> findAllByOrderByFechaDesc();

    @EntityGraph(attributePaths = "cliente")
    List<Pedido> findByCliente_UsernameOrderByFechaDesc(String username);
}
