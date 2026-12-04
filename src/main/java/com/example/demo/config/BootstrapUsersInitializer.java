package com.example.demo.config;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.example.demo.models.Rol;
import com.example.demo.models.Usuario;
import com.example.demo.repositories.UsuarioRepository;

@Component
public class BootstrapUsersInitializer implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final List<CuentaInicial> cuentas;

    public BootstrapUsersInitializer(
            UsuarioRepository usuarios,
            PasswordEncoder passwordEncoder,
            @Value("${FACTORY_ADMIN_USERNAME:admin}") String adminUsername,
            @Value("${FACTORY_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${FACTORY_VENDEDOR_USERNAME:vendedor}") String vendedorUsername,
            @Value("${FACTORY_VENDEDOR_PASSWORD:}") String vendedorPassword,
            @Value("${FACTORY_CLIENTE_USERNAME:cliente}") String clienteUsername,
            @Value("${FACTORY_CLIENTE_PASSWORD:}") String clientePassword) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.cuentas = List.of(
                new CuentaInicial(adminUsername, adminPassword, Rol.ADMIN, "FACTORY_ADMIN_PASSWORD"),
                new CuentaInicial(vendedorUsername, vendedorPassword, Rol.VENDEDOR, "FACTORY_VENDEDOR_PASSWORD"),
                new CuentaInicial(clienteUsername, clientePassword, Rol.CLIENTE, "FACTORY_CLIENTE_PASSWORD"));
    }

    @Override
    public void run(ApplicationArguments args) {
        Set<String> usernames = cuentas.stream()
                .map(cuenta -> cuenta.username().trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (usernames.size() != cuentas.size() || usernames.contains("")) {
            throw new IllegalStateException("Los nombres de las cuentas iniciales deben ser distintos y no vacíos");
        }

        List<CuentaInicial> faltantes = cuentas.stream()
                .filter(cuenta -> !usuarios.existsByUsername(cuenta.username()))
                .toList();

        for (CuentaInicial cuenta : faltantes) {
            if (cuenta.password().isBlank()) {
                throw new IllegalStateException(
                        "Define la variable de entorno " + cuenta.variablePassword()
                                + " antes de iniciar la aplicación por primera vez");
            }
            if (cuenta.password().length() < 12) {
                throw new IllegalStateException(
                        "La contraseña de " + cuenta.variablePassword() + " debe tener al menos 12 caracteres");
            }
        }

        for (CuentaInicial cuenta : faltantes) {
            usuarios.save(new Usuario(
                    cuenta.username().trim(),
                    passwordEncoder.encode(cuenta.password()),
                    cuenta.rol()));
        }
    }

    private record CuentaInicial(String username, String password, Rol rol, String variablePassword) {
    }
}
