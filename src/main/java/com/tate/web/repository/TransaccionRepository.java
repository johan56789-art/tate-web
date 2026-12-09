package com.tate.web.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tate.web.model.Transaccion;

public interface TransaccionRepository extends JpaRepository<Transaccion, Integer> {

    List<Transaccion> findByUsuarioId(Integer usuarioId);

    List<Transaccion> findByFechaCompraBetween(LocalDateTime inicio, LocalDateTime fin);
}