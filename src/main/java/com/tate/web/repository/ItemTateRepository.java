package com.tate.web.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.tate.web.model.ItemTate;

public interface ItemTateRepository extends JpaRepository<ItemTate, Integer> {
    List<ItemTate> findBySede(String sede);
    List<ItemTate> findByTipo(String tipo);
}