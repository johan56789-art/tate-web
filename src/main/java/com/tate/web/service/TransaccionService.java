package com.tate.web.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tate.web.model.Bitacora;
import com.tate.web.model.ItemTate;
import com.tate.web.model.Transaccion;
import com.tate.web.model.Usuario;
import com.tate.web.repository.BitacoraRepository;
import com.tate.web.repository.ItemTateRepository;
import com.tate.web.repository.TransaccionRepository;
import com.tate.web.repository.UsuarioRepository;

@Service
public class TransaccionService {

    private final TransaccionRepository transaccionRepository;
    private final UsuarioRepository usuarioRepository;
    private final ItemTateRepository itemTateRepository;
    private final BitacoraRepository bitacoraRepository;
    private final BitacoraService bitacoraService;

    public TransaccionService(
            TransaccionRepository transaccionRepository,
            UsuarioRepository usuarioRepository,
            ItemTateRepository itemTateRepository,
            BitacoraRepository bitacoraRepository,
            BitacoraService bitacoraService) {
        this.transaccionRepository = transaccionRepository;
        this.usuarioRepository = usuarioRepository;
        this.itemTateRepository = itemTateRepository;
        this.bitacoraRepository = bitacoraRepository;
        this.bitacoraService = bitacoraService;
    }

    public List<Transaccion> listarTransacciones() {
        return transaccionRepository.findAll();
    }

    public List<Transaccion> listarPorUsuario(Integer usuarioId) {
        return transaccionRepository.findByUsuarioId(usuarioId);
    }

    public List<Transaccion> listarPorRangoFechas(LocalDate desde, LocalDate hasta) {
        LocalDateTime inicio = desde != null
                ? desde.atStartOfDay()
                : LocalDate.of(2000, 1, 1).atStartOfDay();
        LocalDateTime fin = hasta != null
                ? hasta.atTime(LocalTime.MAX)
                : LocalDate.of(2100, 12, 31).atTime(LocalTime.MAX);
        return transaccionRepository.findByFechaCompraBetween(inicio, fin);
    }

    public List<Bitacora> listarBitacora() {
        return bitacoraRepository.findAll();
    }

    @Transactional
    public Transaccion registrarCompra(Integer usuarioId, Integer itemId, Integer cantidad, String ipCliente) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con id: " + usuarioId));

        if (Boolean.TRUE.equals(usuario.getBloqueado())) {
            bitacoraService.registrar(
                    usuario,
                    "COMPRA_BLOQUEADA",
                    "Intento de compra de usuario bloqueado: " + usuario.getEmail(),
                    ipCliente
            );
            throw new IllegalStateException("El usuario está bloqueado y no puede realizar compras.");
        }

        ItemTate item = itemTateRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Ítem no encontrado con id: " + itemId));

        if (item.getCupo() == null || item.getCupo() < cantidad) {
            bitacoraService.registrar(
                    usuario,
                    "COMPRA_SIN_CUPO",
                    "Cupo insuficiente para ítem #" + itemId + " (solicitado: " + cantidad + ", disponible: " + item.getCupo() + ")",
                    ipCliente
            );
            throw new IllegalStateException("Cupo insuficiente para el ítem seleccionado.");
        }

        item.setCupo(item.getCupo() - cantidad);
        itemTateRepository.save(item);

        BigDecimal total = item.getPrecio().multiply(BigDecimal.valueOf(cantidad));

        Transaccion tx = new Transaccion();
        tx.setUsuario(usuario);
        tx.setItem(item);
        tx.setCantidad(cantidad);
        tx.setTotal(total);
        tx.setEstado("PENDIENTE");
        tx.setFechaCompra(LocalDateTime.now());

        Transaccion guardada = transaccionRepository.save(tx);

        bitacoraService.registrar(
                usuario,
                "COMPRA_CREADA",
                "Transacción #" + guardada.getId() + " por $" + total + " (ítem #" + itemId + ", cant: " + cantidad + ")",
                ipCliente
        );

        return guardada;
    }

    @Transactional
    public Transaccion cambiarEstadoTransaccion(Integer id, String nuevoEstado, Usuario actor, String ipCliente) {
        Transaccion tx = transaccionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transacción no encontrada con id: " + id));

        String estadoNormalizado = nuevoEstado != null ? nuevoEstado.trim().toUpperCase() : "";
        if (!"APROBADA".equals(estadoNormalizado) && !"RECHAZADA".equals(estadoNormalizado)) {
            throw new IllegalArgumentException("Estado inválido. Solo se permite APROBADA o RECHAZADA.");
        }

        if (!"PENDIENTE".equalsIgnoreCase(tx.getEstado())) {
            throw new IllegalStateException("Solo se pueden actualizar transacciones en estado PENDIENTE.");
        }

        if ("RECHAZADA".equals(estadoNormalizado) && tx.getItem() != null && tx.getCantidad() != null) {
            ItemTate item = tx.getItem();
            item.setCupo(item.getCupo() + tx.getCantidad());
            itemTateRepository.save(item);
        }

        tx.setEstado(estadoNormalizado);
        Transaccion guardada = transaccionRepository.save(tx);

        String accionBitacora = "APROBADA".equals(estadoNormalizado)
                ? "APROBAR_TRANSACCION"
                : "RECHAZAR_TRANSACCION";

        bitacoraService.registrar(
                actor,
                accionBitacora,
                "Transacción #" + guardada.getId() + " marcada como " + estadoNormalizado,
                ipCliente
        );

        return guardada;
    }

    @Transactional
    public Transaccion aprobarTransaccion(Integer id, Usuario actor, String ipCliente) {
        return cambiarEstadoTransaccion(id, "APROBADA", actor, ipCliente);
    }
}