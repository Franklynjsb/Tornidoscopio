package com.tornidoscopio.tp.excepciones;

/**
 * CU033 - Flujo Alternativo 4.A: error al comunicarse con el servicio externo de IA.
 */
public class ServicioIAException extends RuntimeException {

    public static final String MENSAJE_DEFAULT =
            "Ocurrió un error al comunicarse con el servicio de IA. Intente nuevamente más tarde";

    public ServicioIAException(String mensaje) {
        super(mensaje);
    }

    public ServicioIAException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
