package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dto.ConsultorDTO;
import com.tornidoscopio.tp.servicio.GestorAutenticacion;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controlador REST para las operaciones del Consultor (CU01).
 */
@RestController
@RequestMapping("/api")
public class ConsultorController {

    private final GestorAutenticacion gestorAutenticacion;

    public ConsultorController(GestorAutenticacion gestorAutenticacion) {
        this.gestorAutenticacion = gestorAutenticacion;
    }

    @PostMapping("/auth/consultor")
    public Map<String, Boolean> loginConsultor(@RequestBody(required = false) ConsultorDTO request) {
        String usuario = null;
        String password = null;
        if (request != null) {
            usuario = request.getUsuario();
            password = request.getPassword();
        }
        Boolean autenticado = gestorAutenticacion.loginConsultor(usuario, password);
        return Map.of("autenticado", Boolean.TRUE.equals(autenticado));
    }
}
