package com.adoptar.refugios.dto;

import com.adoptar.refugios.dominio.estadoverificacion;
import com.adoptar.refugios.dominio.refugio;

public class refugioResponse {
    public Long usuarioId;
    public String razonSocial;
    public String descripcion;
    public String provincia;
    public String localidad;
    public estadoverificacion estadoVerificacion;

    public refugioResponse(refugio refugio) {
        this.usuarioId = refugio.getUsuarioId();
        this.razonSocial = refugio.getRazonSocial();
        this.descripcion = refugio.getDescripcion();
        this.provincia = refugio.getProvincia();
        this.localidad = refugio.getLocalidad();
        this.estadoVerificacion = refugio.getEstadoVerificacion();
    }
}