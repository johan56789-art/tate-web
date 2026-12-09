package com.tate.web.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tate.web.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByEmail(String email);
}