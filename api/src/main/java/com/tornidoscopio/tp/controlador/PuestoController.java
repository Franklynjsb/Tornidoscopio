package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dto.CompetenciaRequeridaDTO;
import com.tornidoscopio.tp.dto.EmpresaDTO;
import com.tornidoscopio.tp.dto.PuestoDTO;
import com.tornidoscopio.tp.servicio.GestorPuestos;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST para el CU009-Dar de alta puesto y sus selectores.
 * Las competencias del selector se obtienen con GET /api/competencias (PreguntaController).
 */
@RestController
@RequestMapping("/api")
public class PuestoController {

    private final GestorPuestos gestorPuestos;

    public PuestoController(GestorPuestos gestorPuestos) {
        this.gestorPuestos = gestorPuestos;
    }

    // Selector de empresas
    @GetMapping("/empresas")
    public List<EmpresaDTO> listarEmpresas() {
        return gestorPuestos.listarEmpresas();
    }

    @GetMapping("/puestos")
    public List<PuestoDTO> buscarPuestos(
            @RequestParam(required = false, defaultValue = "") String criterio) {
        return gestorPuestos.buscarPuestos(criterio);
    }

    // CU009 - Dar de alta puesto
    @PostMapping("/puestos")
    public ResponseEntity<?> altaPuesto(@RequestBody AltaPuestoRequest request) {
        PuestoDTO puestoDTO = request.getPuesto();
        List<CompetenciaRequeridaDTO> competencias = request.getCompetencias();

        // Flujo 2.A: se informan TODAS las omisiones/errores juntos
        List<String> errores = new ArrayList<>(gestorPuestos.validarOmisiones(puestoDTO));
        errores.addAll(gestorPuestos.validarCompetencias(competencias));
        if (!errores.isEmpty()) {
            return respuestaValidacion("OMISIONES", "Faltan datos obligatorios o hay datos inválidos", errores);
        }

        // Flujo 2.B (código/nombre duplicado) lo resuelve el gestor lanzando PuestoDuplicadoException (409)
        PuestoDTO creado = gestorPuestos.altaPuesto(puestoDTO, competencias);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    private ResponseEntity<Map<String, Object>> respuestaValidacion(
            String codigo,
            String mensaje,
            List<String> detalles) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("codigo", codigo);
        body.put("mensaje", mensaje);
        body.put("detalles", detalles);
        return ResponseEntity.badRequest().body(body);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AltaPuestoRequest {
        private PuestoDTO puesto;
        private List<CompetenciaRequeridaDTO> competencias;
    }
}
