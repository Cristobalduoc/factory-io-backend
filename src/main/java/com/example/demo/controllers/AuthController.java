package com.example.demo.controllers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.example.demo.dto.RegistroClienteRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.services.RefreshTokenService;
import com.example.demo.services.UsuarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String REFRESH_COOKIE = "factory_refresh";
    private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final AuthenticationManager manager;
    private final JwtEncoder encoder;
    private final UsuarioService usuarioService;
    private final RefreshTokenService refreshTokenService;
    private final UserDetailsService userDetailsService;
    private final boolean secureRefreshCookie;
    private final String refreshCookieSameSite;

    AuthController(
            AuthenticationManager manager,
            JwtEncoder encoder,
            UsuarioService usuarioService,
            RefreshTokenService refreshTokenService,
            UserDetailsService userDetailsService,
            @Value("${factory.auth.refresh-cookie-secure:false}") boolean secureRefreshCookie,
            @Value("${factory.auth.refresh-cookie-same-site:Strict}") String refreshCookieSameSite) {
        this.manager = manager;
        this.encoder = encoder;
        this.usuarioService = usuarioService;
        this.refreshTokenService = refreshTokenService;
        this.userDetailsService = userDetailsService;
        this.secureRefreshCookie = secureRefreshCookie;
        this.refreshCookieSameSite = normalizarSameSite(refreshCookieSameSite, secureRefreshCookie);
    }

    record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    record LoginResponse(String accessToken, String tokenType, String role) {
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UsuarioResponse registrarCliente(@Valid @RequestBody RegistroClienteRequest request) {
        return usuarioService.registrarCliente(request);
    }

    @PostMapping("/login")
    ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest input) {
        Authentication auth = manager.authenticate(
                new UsernamePasswordAuthenticationToken(input.username(), input.password()));
        LoginResponse response = crearRespuestaLogin(auth.getName(), auth.getAuthorities());
        String refreshToken = refreshTokenService.create(auth.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, crearCookie(refreshToken).toString())
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PostMapping("/refresh")
    ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        Optional<RefreshTokenService.RotatedToken> rotated = refreshTokenService.rotate(refreshToken);
        if (rotated.isEmpty()) {
            return respuestaNoAutorizada();
        }

        try {
            UserDetails user = userDetailsService.loadUserByUsername(rotated.get().username());
            LoginResponse response = crearRespuestaLogin(user.getUsername(), user.getAuthorities());
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, crearCookie(rotated.get().value()).toString())
                    .cacheControl(CacheControl.noStore())
                    .body(response);
        } catch (UsernameNotFoundException exception) {
            refreshTokenService.revoke(rotated.get().value());
            return respuestaNoAutorizada();
        }
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        refreshTokenService.revoke(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieExpirada().toString())
                .cacheControl(CacheControl.noStore())
                .build();
    }

    private LoginResponse crearRespuestaLogin(
            String username, Collection<? extends GrantedAuthority> authorities) {
        List<String> roles = authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        if (roles.isEmpty()) {
            throw new IllegalStateException("El usuario autenticado no tiene un rol asignado");
        }

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ecommerce-clase")
                .subject(username)
                .claim("roles", roles)
                .issuedAt(now).expiresAt(now.plus(30, ChronoUnit.MINUTES)).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
        return new LoginResponse(token, "Bearer", roles.get(0).replaceFirst("^ROLE_", ""));
    }

    private ResponseCookie crearCookie(String refreshToken) {
        return ResponseCookie.from(REFRESH_COOKIE, refreshToken)
                .httpOnly(true)
                .secure(secureRefreshCookie)
                .sameSite(refreshCookieSameSite)
                .path(REFRESH_COOKIE_PATH)
                .maxAge(RefreshTokenService.TOKEN_LIFETIME)
                .build();
    }

    private ResponseCookie cookieExpirada() {
        return ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(secureRefreshCookie)
                .sameSite(refreshCookieSameSite)
                .path(REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }

    private ResponseEntity<LoginResponse> respuestaNoAutorizada() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.SET_COOKIE, cookieExpirada().toString())
                .cacheControl(CacheControl.noStore())
                .build();
    }

    private String normalizarSameSite(String value, boolean secure) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "strict" -> "Strict";
            case "lax" -> "Lax";
            case "none" -> {
                if (!secure) {
                    throw new IllegalArgumentException("SameSite=None requiere una cookie Secure");
                }
                yield "None";
            }
            default -> throw new IllegalArgumentException(
                    "FACTORY_REFRESH_COOKIE_SAME_SITE debe ser Strict, Lax o None");
        };
    }
}
