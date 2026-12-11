package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dto.OpcionRespuestaDTO;
import com.tornidoscopio.tp.servicio.GestorOpcionesRespuesta;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para los Casos de Uso CU024 (Gestionar Opciones de Respuestas)
 * y CU029 (Dar de alta Opción de Respuesta), además de proveer el listado al selector de CU021.
 */
@RestController
@RequestMapping("/api/opciones-respuesta")
public class OpcionRespuestaController {

    private final GestorOpcionesRespuesta gestorOpcionesRespuesta;

    public OpcionRespuestaController(GestorOpcionesRespuesta gestorOpcionesRespuesta) {
        this.gestorOpcionesRespuesta = gestorOpcionesRespuesta;
    }

    // CU024 (Pasos 3 y 4) y CU021 (selector)
    @GetMapping
    public List<OpcionRespuestaDTO> buscarOpcionesRespuesta(
            @RequestParam(required = false, defaultValue = "") String criterios) {
        return gestorOpcionesRespuesta.buscar(criterios);
    }

    // CU029 (Pasos 2 y 3)
    @PostMapping
    public ResponseEntity<OpcionRespuestaDTO> altaOpcionRespuesta(@RequestBody OpcionRespuestaDTO dto) {
        gestorOpcionesRespuesta.alta(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }
}
