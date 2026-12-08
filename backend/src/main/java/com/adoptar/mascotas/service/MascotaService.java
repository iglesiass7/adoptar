package com.adoptar.mascotas.service;

import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.MascotaDadaDeBajaEvent;
import com.adoptar.mascotas.dominio.RefugioNoVerificadoException;
import com.adoptar.mascotas.dto.DatosMascotaRequest;
import com.adoptar.mascotas.dto.FiltroMascotas;
import com.adoptar.mascotas.dto.MascotaFichaResponse;
import com.adoptar.mascotas.dto.MascotaResumenResponse;
import com.adoptar.mascotas.repository.MascotaRepository;
import com.adoptar.mascotas.repository.MascotaSpecs;
import com.adoptar.refugios.dominio.refugio;
import com.adoptar.refugios.service.refugioService;
import com.adoptar.shared.exception.AccesoDenegadoException;
import com.adoptar.shared.exception.RecursoNoEncontradoException;
import com.adoptar.usuarios.dto.Pagina;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * M2 · Catálogo de mascotas: casos de uso CU-06 a CU-10.
 * <p>
 * Orquesta cada caso de uso: busca lo que necesita, controla los permisos y le delega las
 * reglas a la entidad {@link Mascota}. Al refugio lo consulta a través de su service (M4),
 * nunca yendo directo a su tabla.
 */
@Service
public class MascotaService {

    /** Máximo de resultados por página, para que nadie pida 10.000 de una vez. */
    static final int MAXIMO_POR_PAGINA = 100;

    private final MascotaRepository mascotas;
    private final refugioService refugios;
    private final ApplicationEventPublisher eventos;

    public MascotaService(MascotaRepository mascotas, refugioService refugios, ApplicationEventPublisher eventos) {
        this.mascotas = mascotas;
        this.refugios = refugios;
        this.eventos = eventos;
    }

    /**
     * CU-06 · Publicar una mascota.
     *
     * @throws RefugioNoVerificadoException si el refugio todavía no fue verificado (regla 11)
     */
    @Transactional
    public MascotaFichaResponse publicar(Long refugioId, DatosMascotaRequest datos) {
        refugio fichaRefugio = refugios.obtener(refugioId);
        if (!fichaRefugio.puedePublicar()) {
            throw new RefugioNoVerificadoException();
        }
        Mascota mascota = Mascota.publicar(refugioId,
                datos.aDominio(fichaRefugio.getProvincia(), fichaRefugio.getLocalidad()));
        return MascotaFichaResponse.de(mascotas.save(mascota), fichaRefugio.getRazonSocial());
    }

    /** CU-07 · Buscar mascotas con filtros, paginado y con las más nuevas primero. */
    @Transactional(readOnly = true)
    public Pagina<MascotaResumenResponse> buscar(FiltroMascotas filtro, int pagina, int porPagina) {
        PageRequest pedido = PageRequest.of(Math.max(pagina, 0), Math.clamp(porPagina, 1, MAXIMO_POR_PAGINA),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return Pagina.de(mascotas.findAll(MascotaSpecs.segun(filtro), pedido), MascotaResumenResponse::de);
    }

    /**
     * CU-08 · Ver la ficha de una mascota. Es pública.
     *
     * @throws RecursoNoEncontradoException si la mascota no existe
     */
    @Transactional(readOnly = true)
    public MascotaFichaResponse obtenerFicha(Long id) {
        Mascota mascota = buscarPorId(id);
        return MascotaFichaResponse.de(mascota, refugios.obtener(mascota.getRefugioId()).getRazonSocial());
    }

    /** Para otros módulos (por ejemplo solicitudes): la entidad mascota. */
    @Transactional(readOnly = true)
    public Mascota obtener(Long id) {
        return buscarPorId(id);
    }

    /**
     * CU-09 · Editar una mascota. Solo el refugio que la publicó.
     *
     * @throws AccesoDenegadoException si la mascota es de otro refugio
     */
    @Transactional
    public MascotaFichaResponse editar(Long id, Long refugioId, DatosMascotaRequest datos) {
        Mascota mascota = buscarDelRefugio(id, refugioId);
        refugio fichaRefugio = refugios.obtener(refugioId);
        mascota.actualizar(datos.aDominio(fichaRefugio.getProvincia(), fichaRefugio.getLocalidad()));
        return MascotaFichaResponse.de(mascota, fichaRefugio.getRazonSocial());
    }

    /**
     * CU-10 · Dar de baja una mascota (baja lógica, regla 12). Solo el refugio que la publicó.
     * Si de verdad cambió de estado, avisa con un evento para que el módulo de solicitudes
     * cancele las que estén activas.
     *
     * @throws AccesoDenegadoException si la mascota es de otro refugio
     */
    @Transactional
    public void darDeBaja(Long id, Long refugioId) {
        Mascota mascota = buscarDelRefugio(id, refugioId);
        if (mascota.darDeBaja()) {
            eventos.publishEvent(new MascotaDadaDeBajaEvent(mascota.getId()));
        }
    }

    private Mascota buscarPorId(Long id) {
        return mascotas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Mascota", id));
    }

    /** Busca la mascota y controla que sea del refugio que hace el pedido. */
    private Mascota buscarDelRefugio(Long id, Long refugioId) {
        Mascota mascota = buscarPorId(id);
        if (!mascota.perteneceA(refugioId)) {
            throw new AccesoDenegadoException("Esta mascota es de otro refugio");
        }
        return mascota;
    }
}
