package com.example.demo.services;

import com.example.demo.dto.CrearPedidoRequest;
import com.example.demo.dto.ItemPedidoRequest;
import com.example.demo.dto.PedidoItemResponse;
import com.example.demo.dto.PedidoResponse;
import com.example.demo.exceptions.StockInsuficienteException;
import com.example.demo.exceptions.EstadoPedidoFinalizadoException;
import com.example.demo.models.DetallePedido;
import com.example.demo.models.EstadoPedido;
import com.example.demo.models.Pedido;
import com.example.demo.models.Producto;
import com.example.demo.models.Usuario;
import com.example.demo.repositories.DetallePedidoRepository;
import com.example.demo.repositories.PedidoRepository;
import com.example.demo.repositories.ProductoRepository;
import com.example.demo.repositories.UsuarioRepository;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class PedidoService {
    private final PedidoRepository pedidos;
    private final DetallePedidoRepository detalles;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;

    public PedidoService(PedidoRepository pedidos,
            DetallePedidoRepository detalles,
            ProductoRepository productos,
            UsuarioRepository usuarios) {
        this.pedidos = pedidos;
        this.detalles = detalles;
        this.productos = productos;
        this.usuarios = usuarios;
    }

    @Transactional
    public PedidoResponse crear(CrearPedidoRequest request, String username) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("El carrito está vacío");
        }

        Map<Long, Integer> cantidades = new TreeMap<>();
        for (ItemPedidoRequest item : request.items()) {
            if (item == null || item.productoId() == null
                    || item.cantidad() == null || item.cantidad() <= 0) {
                throw new IllegalArgumentException("Item de pedido inválido");
            }

            try {
                cantidades.merge(item.productoId(), item.cantidad(), Math::addExact);
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException(
                        "La cantidad solicitada es demasiado grande");
            }
        }

        Usuario cliente = usuarios.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No se encontró el usuario autenticado"));
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedidos.save(pedido);

        BigDecimal total = BigDecimal.ZERO;
        List<PedidoItemResponse> itemsResponse = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : cantidades.entrySet()) {
            Producto producto = productos.findByIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Producto inexistente con id " + entry.getKey()));

            int cantidad = entry.getValue();
            if (producto.getStock() == null || producto.getStock() < cantidad) {
                throw new StockInsuficienteException(
                        "Stock insuficiente para el producto " + producto.getNombre());
            }

            producto.setStock(producto.getStock() - cantidad);

            BigDecimal precio = producto.getPrecio();
            if (precio == null) {
                throw new IllegalArgumentException(
                        "El producto no tiene un precio válido");
            }

            total = total.add(precio.multiply(BigDecimal.valueOf(cantidad)));
            detalles.save(new DetallePedido(pedido, producto, cantidad, precio));
            itemsResponse.add(new PedidoItemResponse(
                    producto.getId(),
                    producto.getNombre(),
                    cantidad,
                    precio,
                    precio.multiply(BigDecimal.valueOf(cantidad))));
        }

        pedido.setTotal(total);
        return respuesta(pedido, itemsResponse);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarTodos() {
        return respuestas(pedidos.findAllByOrderByFechaDesc());
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarDelCliente(String username) {
        return respuestas(pedidos.findByCliente_UsernameOrderByFechaDesc(username));
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtener(Long id) {
        Pedido pedido = pedidos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No existe el pedido con id " + id));
        return respuestas(List.of(pedido)).get(0);
    }

    @Transactional
    public PedidoResponse avanzarEstado(Long id) {
        Pedido pedido = pedidos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No existe el pedido con id " + id));
        EstadoPedido siguiente = pedido.getEstado().siguiente()
                .orElseThrow(() -> new EstadoPedidoFinalizadoException(
                        "El pedido ya fue entregado y no puede avanzar"));
        pedido.setEstado(siguiente);
        return respuestas(List.of(pedido)).get(0);
    }

    private List<PedidoResponse> respuestas(List<Pedido> pedidosEncontrados) {
        if (pedidosEncontrados.isEmpty()) {
            return List.of();
        }

        List<Long> ids = pedidosEncontrados.stream().map(Pedido::getId).toList();
        Map<Long, List<PedidoItemResponse>> itemsPorPedido = new HashMap<>();
        for (DetallePedido detalle : detalles.findAllForPedidos(ids)) {
            BigDecimal subtotal = detalle.getPrecioUnitario()
                    .multiply(BigDecimal.valueOf(detalle.getCantidad()));
            itemsPorPedido.computeIfAbsent(
                    detalle.getPedido().getId(), ignored -> new ArrayList<>())
                    .add(new PedidoItemResponse(
                            detalle.getProducto().getId(),
                            detalle.getProducto().getNombre(),
                            detalle.getCantidad(),
                            detalle.getPrecioUnitario(),
                            subtotal));
        }

        return pedidosEncontrados.stream()
                .map(pedido -> respuesta(
                        pedido,
                        itemsPorPedido.getOrDefault(pedido.getId(), List.of())))
                .toList();
    }

    private PedidoResponse respuesta(Pedido pedido, List<PedidoItemResponse> items) {
        String username = pedido.getCliente() == null
                ? null
                : pedido.getCliente().getUsername();
        return new PedidoResponse(
                pedido.getId(),
                pedido.getFecha(),
                pedido.getTotal(),
                pedido.getEstado().name(),
                username,
                List.copyOf(items));
    }
}
