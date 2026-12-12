
package com.tornidoscopio.tp.excepciones;

/** CU009 - Flujo alternativo 2.B: el código y/o el nombre del puesto ya existen. */
public class PuestoDuplicadoException extends RuntimeException {
    public PuestoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}