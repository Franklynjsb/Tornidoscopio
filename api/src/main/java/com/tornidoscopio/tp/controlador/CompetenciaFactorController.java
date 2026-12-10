package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dto.CompetenciaDTO;
import com.tornidoscopio.tp.dto.FactorDTO;
import com.tornidoscopio.tp.servicio.GestorCompetencias;
import com.tornidoscopio.tp.servicio.GestorFactores;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para los Casos de Uso CU013 (Dar de alta Competencia)
 * y CU017 (Dar de alta Factor).
 */
@RestController
@RequestMapping("/api")
public class CompetenciaFactorController {

    private final GestorCompetencias gestorCompetencias;
    private final GestorFactores gestorFactores;

    public CompetenciaFactorController(
            GestorCompetencias gestorCompetencias,
            GestorFactores gestorFactores) {
        this.gestorCompetencias = gestorCompetencias;
        this.gestorFactores = gestorFactores;
    }

    // =========================================================================
    // CU013 - Dar de alta Competencia
    // =========================================================================

    @PostMapping("/competencias")
    public ResponseEntity<CompetenciaDTO> altaCompetencia(@RequestBody CompetenciaDTO dto) {
        gestorCompetencias.alta(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    // =========================================================================
    // CU017 - Dar de alta Factor (y consulta general de factores activos)
    // =========================================================================

    @GetMapping("/factores")
    public List<FactorDTO> buscarFactores(
            @RequestParam(required = false, defaultValue = "") String criterios) {
        return gestorFactores.buscar(criterios);
    }

    @PostMapping("/factores")
    public ResponseEntity<FactorDTO> altaFactor(@RequestBody FactorDTO dto) {
        gestorFactores.alta(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }
}
