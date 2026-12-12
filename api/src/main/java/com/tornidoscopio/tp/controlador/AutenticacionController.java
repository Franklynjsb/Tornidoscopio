package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dominio.TipoDocumento;
import com.tornidoscopio.tp.dto.CandidatoClaveDTO;
import com.tornidoscopio.tp.dto.ConsultorDTO;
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

    @PostMapping("/consultor")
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

    @PostMapping("/candidato")
    public Map<String, Boolean> loginCandidato(@RequestBody(required = false) CandidatoClaveDTO request) {
        TipoDocumento tipoDocumento = null;
        String nroDocumento = null;
        String claveIngreso = null;
        if (request != null) {
            tipoDocumento = request.getTipoDocumento();
            nroDocumento = request.getNroDocumento();
            claveIngreso = request.getClaveIngreso();
        }
        Boolean autenticado = gestorAutenticacion.loginCandidato(tipoDocumento, nroDocumento, claveIngreso);
        return Map.of("autenticado", Boolean.TRUE.equals(autenticado));
    }
}
