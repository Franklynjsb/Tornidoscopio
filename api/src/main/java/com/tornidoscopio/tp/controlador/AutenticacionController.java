package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dto.AdministradorDTO;
import com.tornidoscopio.tp.dto.CandidatoClaveDTO;
import com.tornidoscopio.tp.servicio.GestorAutenticacion;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador REST para el Caso de Uso CU01 (Autenticar Usuario).
 */
@RestController
@RequestMapping("/api/auth")
public class AutenticacionController {

    private final GestorAutenticacion gestorAutenticacion;

    public AutenticacionController(GestorAutenticacion gestorAutenticacion) {
        this.gestorAutenticacion = gestorAutenticacion;
    }

    @PostMapping({"/consultor", "/admin"})
    public Map<String, Boolean> loginConsultor(@RequestBody(required = false) AdministradorDTO request) {
        String usuario = request != null ? request.getUsuario() : null;
        String password = request != null ? request.getPassword() : null;
        Boolean autenticado = gestorAutenticacion.loginConsultor(usuario, password);
        return Map.of("autenticado", Boolean.TRUE.equals(autenticado));
    }

    @PostMapping("/candidato")
    public Map<String, Boolean> loginCandidato(@RequestBody(required = false) CandidatoClaveDTO request) {
        Boolean autenticado = gestorAutenticacion.loginCandidato(
                request != null ? request.getTipoDocumento() : null,
                request != null ? request.getNroDocumento() : null,
                request != null ? request.getClaveIngreso() : null
        );
        return Map.of("autenticado", Boolean.TRUE.equals(autenticado));
    }
}
