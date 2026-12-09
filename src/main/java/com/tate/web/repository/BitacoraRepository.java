package com.tate.web.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tate.web.model.Bitacora;

public interface BitacoraRepository extends JpaRepository<Bitacora, Integer> {
    List<Bitacora> findAllByOrderByFechaHoraDesc();
}