package com.adoptar.refugios.service;

import com.adoptar.refugios.dominio.estadoverificacion;
import com.adoptar.refugios.dominio.refugio;
import com.adoptar.refugios.repository.refugioRepository;
import com.adoptar.shared.exception.RecursoNoEncontradoException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class refugioService {

    private final refugioRepository refugioRepository;

    public refugioService(refugioRepository refugioRepository) {
        this.refugioRepository = refugioRepository;
    }

    /**
     * Para otros módulos (por ejemplo mascotas): la ficha de un refugio.
     *
     * @throws RecursoNoEncontradoException si no existe
     */
    public refugio obtener(Long usuarioId) {
        return refugioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Refugio", usuarioId));
    }

    // CU-24: El admin ve los refugios pendientes
    public List<refugio> obtenerPendientes() {
        return refugioRepository.findByEstadoVerificacion(estadoverificacion.PENDIENTE);
    }

    // CU-24: El admin verifica un refugio
    public refugio verificarRefugio(Long usuarioId) {
        refugio refugio = obtener(usuarioId); // si no existe: 404 (con RuntimeException salía un 500)

        refugio.setEstadoVerificacion(estadoverificacion.VERIFICADO);
        return refugioRepository.save(refugio);
    }

    // CU-24: El admin rechaza un refugio
    public refugio rechazarRefugio(Long usuarioId) {
        refugio refugio = obtener(usuarioId);

        refugio.setEstadoVerificacion(estadoverificacion.RECHAZADO);
        return refugioRepository.save(refugio);
    }

    // Para el perfil público (cualquiera puede verlo). Si no existe: 404.
    public refugio obtenerPorId(Long id) {
        return obtener(id);
    }

    // Para el panel del refugio: el controller pasa el id del usuario logueado (sale del token).
    public refugio obtenerMiPerfil(Long usuarioId) {
        return obtener(usuarioId);
    }

}