package com.tornidoscopio.tp.excepciones;

import java.util.List;

public class ReglaNegocioException extends RuntimeException {

    private final String codigo;
    private final List<String> detalles;

    public ReglaNegocioException(String mensaje) {
        this("REGLA_NEGOCIO", mensaje, null);
    }

    public ReglaNegocioException(String codigo, String mensaje, List<String> detalles) {
        super(mensaje);
        this.codigo = codigo != null ? codigo : "REGLA_NEGOCIO";
        this.detalles = detalles;
    }

    public String getCodigo() {
        return codigo;
    }

    public List<String> getDetalles() {
        return detalles;
    }
}
