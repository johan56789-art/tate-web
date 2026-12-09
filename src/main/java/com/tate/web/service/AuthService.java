package com.tate.web.service;

import org.springframework.stereotype.Service;
import com.tate.web.model.Usuario;
import com.tate.web.repository.UsuarioRepository;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;

    public AuthService(UsuarioRepository usuarioRepository, BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
    }

    public Usuario login(String email, String password, String ipCliente) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Debes ingresar email y password.");
        }

        Usuario usuario = usuarioRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> {
                    bitacoraService.registrar(
                            null,
                            "LOGIN_FALLIDO",
                            "Intento de login con email inexistente: " + email.trim(),
                            ipCliente
                    );
                    return new IllegalArgumentException("Credenciales inválidas.");
                });

        if (Boolean.TRUE.equals(usuario.getBloqueado())) {
            bitacoraService.registrar(
                    usuario,
                    "LOGIN_BLOQUEADO",
                    "Intento de login de usuario bloqueado: " + usuario.getEmail(),
                    ipCliente
            );
            throw new IllegalStateException("Tu cuenta está bloqueada.");
        }

        if (!usuario.getPassword().equals(password)) {
            bitacoraService.registrar(
                    usuario,
                    "LOGIN_FALLIDO",
                    "Contraseña incorrecta para: " + usuario.getEmail(),
                    ipCliente
            );
            throw new IllegalArgumentException("Credenciales inválidas.");
        }

        bitacoraService.registrar(
                usuario,
                "LOGIN_EXITOSO",
                "Inicio de sesión de " + usuario.getEmail() + " (" + usuario.getRol() + ")",
                ipCliente
        );

        return usuario;
    }

    public Usuario loginInvitado(String ipCliente) {
        Usuario invitado = new Usuario();
        invitado.setId(0);
        invitado.setNombre("Visitante Invitado");
        invitado.setEmail("invitado@tate.local");
        invitado.setRol("INVITADO");
        invitado.setBloqueado(false);

        bitacoraService.registrar(
                null,
                "LOGIN_INVITADO",
                "Ingreso como INVITADO (sin permisos de compra)",
                ipCliente
        );

        return invitado;
    }

    public void logout(Usuario usuario, String ipCliente) {
        if (usuario != null && !"INVITADO".equals(usuario.getRol())) {
            bitacoraService.registrar(
                    usuario,
                    "LOGOUT",
                    "Cierre de sesión de " + usuario.getEmail(),
                    ipCliente
            );
        }
    }
}