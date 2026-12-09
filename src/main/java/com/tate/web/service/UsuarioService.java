package com.tate.web.service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tate.web.model.Usuario;
import com.tate.web.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private static final Set<String> ROLES_VALIDOS = Set.of("ADMIN", "EMPLEADO", "CLIENTE");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^.{8,}$");

    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;

    public UsuarioService(UsuarioRepository usuarioRepository, BitacoraService bitacoraService) {
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
    }

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll();
    }

    public Usuario buscarPorId(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con id: " + id));
    }

    private Integer generarIdCortoUnico() {
        for (int intento = 0; intento < 200; intento++) {
            int candidato = ThreadLocalRandom.current().nextInt(1000, 1000000);
            if (!usuarioRepository.existsById(candidato)) {
                return candidato;
            }
        }
        throw new IllegalStateException("No se pudo generar un ID único disponible.");
    }

    private void validarCredenciales(String email, String password) {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("El correo electrónico no cumple con el formato válido.");
        }
        if (password == null || !PASSWORD_PATTERN.matcher(password).matches()) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
    }

    @Transactional
    public Usuario registrarInvitado(String nombre, String email, String password, String ipCliente) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        validarCredenciales(email, password);

        String emailLimpio = email.trim().toLowerCase();
        if (usuarioRepository.findByEmail(emailLimpio).isPresent()) {
            throw new IllegalStateException("Ya existe un usuario con ese correo.");
        }

        Usuario nuevo = new Usuario();
        nuevo.setId(generarIdCortoUnico());
        nuevo.setNombre(nombre.trim());
        nuevo.setEmail(emailLimpio);
        nuevo.setPassword(password);
        nuevo.setRol("CLIENTE");
        nuevo.setBloqueado(false);

        Usuario guardado = usuarioRepository.save(nuevo);
        bitacoraService.registrar(
                guardado,
                "REGISTRO_USUARIO",
                "Nuevo usuario registrado: " + guardado.getEmail() + " (ID #" + guardado.getId() + ")",
                ipCliente
        );
        return guardado;
    }

    @Transactional
    public Usuario crearUsuario(String nombre, String email, String password, String rol, String ipCliente) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        validarCredenciales(email, password);

        String rolNormalizado = rol != null ? rol.trim().toUpperCase() : "CLIENTE";
        if (!ROLES_VALIDOS.contains(rolNormalizado)) {
            throw new IllegalArgumentException("Rol inválido. Use ADMIN, EMPLEADO o CLIENTE.");
        }

        String emailLimpio = email.trim().toLowerCase();
        if (usuarioRepository.findByEmail(emailLimpio).isPresent()) {
            throw new IllegalStateException("Ya existe un usuario registrado con el email: " + emailLimpio);
        }

        Usuario nuevo = new Usuario();
        nuevo.setId(generarIdCortoUnico());
        nuevo.setNombre(nombre.trim());
        nuevo.setEmail(emailLimpio);
        nuevo.setPassword(password);
        nuevo.setRol(rolNormalizado);
        nuevo.setBloqueado(false);

        Usuario guardado = usuarioRepository.save(nuevo);
        bitacoraService.registrar(
                guardado,
                "CREAR_USUARIO",
                "Usuario creado: " + guardado.getEmail() + " con rol " + guardado.getRol() + " (ID #" + guardado.getId() + ")",
                ipCliente
        );
        return guardado;
    }

    @Transactional
    public Usuario actualizarUsuario(Integer id, String nombre, String email, String rol, String ipCliente) {
        Usuario usuario = buscarPorId(id);
        if (nombre != null && !nombre.isBlank()) {
            usuario.setNombre(nombre.trim());
        }
        if (email != null && !email.isBlank()) {
            if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
                throw new IllegalArgumentException("Correo electrónico inválido.");
            }
            usuario.setEmail(email.trim().toLowerCase());
        }
        if (rol != null && !rol.isBlank()) {
            String rolNorm = rol.trim().toUpperCase();
            if (!ROLES_VALIDOS.contains(rolNorm)) {
                throw new IllegalArgumentException("Rol inválido.");
            }
            usuario.setRol(rolNorm);
        }

        Usuario actualizado = usuarioRepository.save(usuario);
        bitacoraService.registrar(
                actualizado,
                "ACTUALIZAR_USUARIO",
                "Usuario #" + actualizado.getId() + " actualizado",
                ipCliente
        );
        return actualizado;
    }

    @Transactional
    public Usuario cambiarBloqueo(Integer usuarioId, boolean bloqueado, String ipCliente) {
        Usuario usuario = buscarPorId(usuarioId);
        usuario.setBloqueado(bloqueado);
        Usuario actualizado = usuarioRepository.save(usuario);

        String accion = bloqueado ? "BLOQUEAR_USUARIO" : "DESBLOQUEAR_USUARIO";
        bitacoraService.registrar(
                actualizado,
                accion,
                "Usuario #" + actualizado.getId() + " (" + actualizado.getEmail() + ") bloqueado=" + bloqueado,
                ipCliente
        );
        return actualizado;
    }

    @Transactional
    public void cambiarPassword(Integer usuarioId, String passwordActual, String passwordNueva, String ipCliente) {
        Usuario usuario = buscarPorId(usuarioId);
        if (!usuario.getPassword().equals(passwordActual)) {
            bitacoraService.registrar(
                    usuario,
                    "CAMBIO_PASSWORD_FALLIDO",
                    "Contraseña actual incorrecta para usuario #" + usuarioId,
                    ipCliente
            );
            throw new IllegalArgumentException("La contraseña actual es incorrecta.");
        }
        if (passwordNueva == null || !PASSWORD_PATTERN.matcher(passwordNueva).matches()) {
            throw new IllegalArgumentException("La nueva contraseña debe tener al menos 8 caracteres.");
        }

        usuario.setPassword(passwordNueva);
        usuarioRepository.save(usuario);
        bitacoraService.registrar(
                usuario,
                "CAMBIO_PASSWORD",
                "Contraseña actualizada para usuario #" + usuarioId,
                ipCliente
        );
    }
}