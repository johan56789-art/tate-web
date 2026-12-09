package com.tate.web.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tate.web.model.ItemTate;
import com.tate.web.model.Usuario;
import com.tate.web.repository.ItemTateRepository;
import com.tate.web.repository.UsuarioRepository;

@Service
public class CatalogoService {

    private final ItemTateRepository itemTateRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;

    public CatalogoService(
            ItemTateRepository itemTateRepository,
            UsuarioRepository usuarioRepository,
            BitacoraService bitacoraService) {
        this.itemTateRepository = itemTateRepository;
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
    }

    public List<ItemTate> listarItems() {
        return itemTateRepository.findAll();
    }

    public ItemTate buscarItemPorId(Integer id) {
        return itemTateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ítem no encontrado con id: " + id));
    }

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll();
    }

    @Transactional
    public ItemTate crearItem(String titulo, String sede, String tipo, BigDecimal precio, Integer cupo, Usuario actor, String ip) {
        if (titulo == null || titulo.isBlank() || sede == null || sede.isBlank() || tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException("Título, sede y tipo son obligatorios.");
        }
        if (precio == null || precio.compareTo(BigDecimal.ZERO) < 0 || cupo == null || cupo < 0) {
            throw new IllegalArgumentException("Precio y cupo deben ser mayores o iguales a 0.");
        }

        ItemTate item = new ItemTate();
        item.setTitulo(titulo.trim());
        item.setSede(sede.trim());
        item.setTipo(tipo.trim().toUpperCase());
        item.setPrecio(precio);
        item.setCupo(cupo);

        ItemTate guardado = itemTateRepository.save(item);
        bitacoraService.registrar(actor, "CREAR_ITEM", "Creado ítem #" + guardado.getId() + ": " + guardado.getTitulo(), ip);
        return guardado;
    }

    @Transactional
    public ItemTate actualizarItem(Integer id, String titulo, String sede, String tipo, BigDecimal precio, Integer cupo, Usuario actor, String ip) {
        ItemTate item = buscarItemPorId(id);
        if (titulo != null && !titulo.isBlank()) item.setTitulo(titulo.trim());
        if (sede != null && !sede.isBlank()) item.setSede(sede.trim());
        if (tipo != null && !tipo.isBlank()) item.setTipo(tipo.trim().toUpperCase());
        if (precio != null && precio.compareTo(BigDecimal.ZERO) >= 0) item.setPrecio(precio);
        if (cupo != null && cupo >= 0) item.setCupo(cupo);

        ItemTate actualizado = itemTateRepository.save(item);
        bitacoraService.registrar(actor, "ACTUALIZAR_ITEM", "Actualizado ítem #" + actualizado.getId() + ": " + actualizado.getTitulo(), ip);
        return actualizado;
    }

    @Transactional
    public void eliminarItem(Integer id, Usuario actor, String ip) {
        ItemTate item = buscarItemPorId(id);
        itemTateRepository.delete(item);
        bitacoraService.registrar(actor, "ELIMINAR_ITEM", "Eliminado ítem #" + id + ": " + item.getTitulo(), ip);
    }
}