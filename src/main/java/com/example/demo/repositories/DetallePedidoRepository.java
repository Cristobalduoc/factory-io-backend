package com.example.demo.repositories;

import com.example.demo.models.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {
    boolean existsByProducto_Id(Long productoId);

    @Query("""
            select detalle from DetallePedido detalle
            join fetch detalle.producto
            where detalle.pedido.id in :pedidoIds
            order by detalle.pedido.id, detalle.id
            """)
    List<DetallePedido> findAllForPedidos(@Param("pedidoIds") Collection<Long> pedidoIds);
}
