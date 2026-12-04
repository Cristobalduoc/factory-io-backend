package com.example.demo.controllers;

import com.example.demo.dto.CrearPedidoRequest;
import com.example.demo.dto.PedidoResponse;
import com.example.demo.services.PedidoService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {
    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> crear(
            @Valid @RequestBody CrearPedidoRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pedidoService.crear(request, authentication.getName()));
    }

    @GetMapping
    public List<PedidoResponse> listarTodos() {
        return pedidoService.listarTodos();
    }

    @GetMapping("/mis-pedidos")
    public List<PedidoResponse> listarDelCliente(Authentication authentication) {
        return pedidoService.listarDelCliente(authentication.getName());
    }

    @GetMapping("/{id}")
    public PedidoResponse obtener(@PathVariable Long id) {
        return pedidoService.obtener(id);
    }

    @PatchMapping("/{id}/estado")
    public PedidoResponse avanzarEstado(@PathVariable Long id) {
        return pedidoService.avanzarEstado(id);
    }
}
