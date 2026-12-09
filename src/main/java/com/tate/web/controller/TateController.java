package com.tate.web.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.tate.web.model.Bitacora;
import com.tate.web.model.Transaccion;
import com.tate.web.model.Usuario;
import com.tate.web.service.AuthService;
import com.tate.web.service.BitacoraService;
import com.tate.web.service.CatalogoService;
import com.tate.web.service.TransaccionService;
import com.tate.web.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class TateController {

    private static final String SESION_USUARIO = "USUARIO_LOGUEADO";
    private static final Set<String> ROLES_GESTION = Set.of("ADMIN", "EMPLEADO");

    private final CatalogoService catalogoService;
    private final TransaccionService transaccionService;
    private final UsuarioService usuarioService;
    private final AuthService authService;
    private final BitacoraService bitacoraService;

    public TateController(
            CatalogoService catalogoService,
            TransaccionService transaccionService,
            UsuarioService usuarioService,
            AuthService authService,
            BitacoraService bitacoraService) {
        this.catalogoService = catalogoService;
        this.transaccionService = transaccionService;
        this.usuarioService = usuarioService;
        this.authService = authService;
        this.bitacoraService = bitacoraService;
    }

    private Usuario getSesion(HttpSession session) {
        return (Usuario) session.getAttribute(SESION_USUARIO);
    }

    private boolean esAdmin(Usuario u) {
        return u != null && "ADMIN".equals(u.getRol());
    }

    private boolean esGestor(Usuario u) {
        return u != null && ROLES_GESTION.contains(u.getRol());
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registroPublico(
            @RequestParam String nombre,
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request) {
        try {
            Usuario creado = usuarioService.registrarInvitado(nombre, email, password, request.getRemoteAddr());
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            HttpSession session) {
        try {
            Usuario usuario = authService.login(email, password, request.getRemoteAddr());
            session.setAttribute(SESION_USUARIO, usuario);
            return ResponseEntity.ok(usuario);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/login/invitado")
    public ResponseEntity<?> loginInvitado(HttpServletRequest request, HttpSession session) {
        Usuario invitado = authService.loginInvitado(request.getRemoteAddr());
        session.setAttribute(SESION_USUARIO, invitado);
        return ResponseEntity.ok(invitado);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpSession session) {
        Usuario usuario = getSesion(session);
        authService.logout(usuario, request.getRemoteAddr());
        session.invalidate();
        return ResponseEntity.ok(Map.of("mensaje", "Sesión cerrada"));
    }

    @GetMapping("/sesion")
    public ResponseEntity<?> sesionActual(HttpSession session) {
        Usuario usuario = getSesion(session);
        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("autenticado", false));
        }
        return ResponseEntity.ok(Map.of("autenticado", true, "usuario", usuario));
    }

    @PostMapping("/perfil/password")
    public ResponseEntity<?> cambiarPassword(
            @RequestParam String passwordActual,
            @RequestParam String passwordNueva,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        }
        if ("INVITADO".equals(actual.getRol())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Usted no ha sido registrado anteriormente."));
        }
        try {
            usuarioService.cambiarPassword(actual.getId(), passwordActual, passwordNueva, request.getRemoteAddr());
            return ResponseEntity.ok(Map.of("mensaje", "Contraseña actualizada."));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/estado")
    public Map<String, Object> estado() {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("aplicacion", "tate-web");
        respuesta.put("estado", "activo");
        respuesta.put("itemsCargados", catalogoService.listarItems().size());
        respuesta.put("usuariosCargados", catalogoService.listarUsuarios().size());
        return respuesta;
    }

    @GetMapping("/items")
    public ResponseEntity<?> items(HttpSession session) {
        if (getSesion(session) == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión o entrar como invitado."));
        }
        return ResponseEntity.ok(catalogoService.listarItems());
    }

    @PostMapping("/items")
    public ResponseEntity<?> crearItem(
            @RequestParam String titulo,
            @RequestParam String sede,
            @RequestParam String tipo,
            @RequestParam BigDecimal precio,
            @RequestParam Integer cupo,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Inicia sesión."));
        if (!esGestor(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden gestionar el catálogo."));
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(catalogoService.crearItem(titulo, sede, tipo, precio, cupo, actual, request.getRemoteAddr()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<?> actualizarItem(
            @PathVariable Integer id,
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String sede,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) BigDecimal precio,
            @RequestParam(required = false) Integer cupo,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Inicia sesión."));
        if (!esGestor(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden gestionar el catálogo."));
        try {
            return ResponseEntity.ok(catalogoService.actualizarItem(id, titulo, sede, tipo, precio, cupo, actual, request.getRemoteAddr()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<?> eliminarItem(@PathVariable Integer id, HttpServletRequest request, HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Inicia sesión."));
        if (!esGestor(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden gestionar el catálogo."));
        try {
            catalogoService.eliminarItem(id, actual, request.getRemoteAddr());
            return ResponseEntity.ok(Map.of("mensaje", "Ítem eliminado"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/usuarios")
    public ResponseEntity<?> usuarios(HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        if (!esAdmin(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo ADMIN puede ver usuarios."));
        return ResponseEntity.ok(usuarioService.listarUsuarios());
    }

    @GetMapping("/usuarios/{id}")
    public ResponseEntity<?> usuarioPorId(@PathVariable Integer id, HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        if (!esAdmin(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo ADMIN."));
        try {
            return ResponseEntity.ok(usuarioService.buscarPorId(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/usuarios")
    public ResponseEntity<?> crearUsuario(
            @RequestParam String nombre,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(defaultValue = "CLIENTE") String rol,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        if (!esAdmin(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo ADMIN puede crear usuarios."));
        try {
            Usuario creado = usuarioService.crearUsuario(nombre, email, password, rol, request.getRemoteAddr());
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PutMapping("/usuarios/{id}")
    public ResponseEntity<?> actualizarUsuario(
            @PathVariable Integer id,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String rol,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Inicia sesión."));
        if (!esAdmin(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo ADMIN."));
        try {
            return ResponseEntity.ok(usuarioService.actualizarUsuario(id, nombre, email, rol, request.getRemoteAddr()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PatchMapping("/usuarios/{id}/bloqueo")
    public ResponseEntity<?> cambiarBloqueo(
            @PathVariable Integer id,
            @RequestParam boolean bloqueado,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        if (!esAdmin(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo ADMIN puede bloquear o desbloquear."));
        try {
            Usuario actualizado = usuarioService.cambiarBloqueo(id, bloqueado, request.getRemoteAddr());
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/transacciones")
    public ResponseEntity<?> transacciones(
            @RequestParam(required = false) Integer usuarioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        if ("INVITADO".equals(actual.getRol())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Usted no ha sido registrado anteriormente."));
        }
        List<Transaccion> resultado;
        if (usuarioId != null) {
            resultado = transaccionService.listarPorUsuario(usuarioId);
        } else if (desde != null || hasta != null) {
            if (!esGestor(actual)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden consultar por fechas."));
            }
            resultado = transaccionService.listarPorRangoFechas(desde, hasta);
        } else {
            if (!esGestor(actual)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden ver todas las transacciones."));
            }
            resultado = transaccionService.listarTransacciones();
        }
        return ResponseEntity.ok(resultado);
    }

    @PatchMapping("/transacciones/{id}/aprobar")
    public ResponseEntity<?> aprobarTransaccion(@PathVariable Integer id, HttpServletRequest request, HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Inicia sesión."));
        if (!esGestor(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden aprobar transacciones."));
        try {
            return ResponseEntity.ok(transaccionService.cambiarEstadoTransaccion(id, "APROBADA", actual, request.getRemoteAddr()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PatchMapping("/transacciones/{id}/rechazar")
    public ResponseEntity<?> rechazarTransaccion(@PathVariable Integer id, HttpServletRequest request, HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Inicia sesión."));
        if (!esGestor(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo EMPLEADO o ADMIN pueden rechazar transacciones."));
        try {
            return ResponseEntity.ok(transaccionService.cambiarEstadoTransaccion(id, "RECHAZADA", actual, request.getRemoteAddr()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/bitacora")
    public ResponseEntity<?> bitacora(HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión."));
        if (!esAdmin(actual)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo ADMIN puede ver la bitácora."));
        List<Bitacora> logs = transaccionService.listarBitacora();
        return ResponseEntity.ok(logs);
    }

    @PostMapping("/transacciones")
    public ResponseEntity<?> crearTransaccion(
            @RequestParam Integer usuarioId,
            @RequestParam Integer itemId,
            @RequestParam Integer cantidad,
            HttpServletRequest request,
            HttpSession session) {
        Usuario actual = getSesion(session);
        if (actual == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Debes iniciar sesión para comprar."));
        }
        if ("INVITADO".equals(actual.getRol())) {
            bitacoraService.registrar(
                    null,
                    "COMPRA_INVITADO_DENEGADA",
                    "Invitado intentó comprar itemId=" + itemId + " (cantidad=" + cantidad + ")",
                    request.getRemoteAddr()
            );
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Los usuarios invitados no pueden realizar compras. Regístrate o inicia sesión con tu cuenta."));
        }
        try {
            Transaccion creada = transaccionService.registrarCompra(
                    usuarioId,
                    itemId,
                    cantidad,
                    request.getRemoteAddr()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(creada);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Map<String, String> error = new HashMap<>();
            error.put("error", ex.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
}