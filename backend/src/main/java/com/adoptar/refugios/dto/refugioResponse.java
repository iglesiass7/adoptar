package com.adoptar.refugios.dto;

import com.adoptar.refugios.dominio.estadoverificacion;
import com.adoptar.refugios.dominio.refugio;

public class refugioResponse {
    public Long usuarioId;
    public String razonSocial;
    // El CUIT y la dirección le sirven al admin para verificar el refugio (CU-24)
    public String cuit;
    public String direccion;
    public String descripcion;
    public String provincia;
    public String localidad;
    public estadoverificacion estadoVerificacion;

    public refugioResponse(refugio refugio) {
        this.usuarioId = refugio.getUsuarioId();
        this.razonSocial = refugio.getRazonSocial();
        this.cuit = refugio.getCuit();
        this.direccion = refugio.getDireccion();
        this.descripcion = refugio.getDescripcion();
        this.provincia = refugio.getProvincia();
        this.localidad = refugio.getLocalidad();
        this.estadoVerificacion = refugio.getEstadoVerificacion();
    }
}