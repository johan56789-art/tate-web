package com.tate.web.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import com.tate.web.model.Bitacora;
import com.tate.web.model.Usuario;
import com.tate.web.repository.BitacoraRepository;

@Service
public class BitacoraService {

    private final BitacoraRepository bitacoraRepository;

    public BitacoraService(BitacoraRepository bitacoraRepository) {
        this.bitacoraRepository = bitacoraRepository;
    }

    public Bitacora registrar(Usuario usuario, String accion, String detalle, String ipCliente) {
        Bitacora registro = new Bitacora();
        registro.setUsuario(usuario);
        registro.setAccion(accion);
        registro.setDetalle(detalle);
        registro.setIpCliente(ipCliente != null ? ipCliente : "127.0.0.1");
        registro.setFechaHora(LocalDateTime.now());
        return bitacoraRepository.save(registro);
    }

    public List<Bitacora> listarRecientes() {
        return bitacoraRepository.findAllByOrderByFechaHoraDesc();
    }
}