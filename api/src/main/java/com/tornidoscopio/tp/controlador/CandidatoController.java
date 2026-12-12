package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dominio.TipoDocumento;
import com.tornidoscopio.tp.dto.CandidatoClaveDTO;
import com.tornidoscopio.tp.dto.ResultadoImportacionDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import com.tornidoscopio.tp.servicio.GestorAutenticacion;
import com.tornidoscopio.tp.servicio.ImportadorCandidatos;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * Controlador REST para las operaciones de Candidato (CU01 y CU06).
 */
@RestController
@RequestMapping("/api")
public class CandidatoController {

    private final GestorAutenticacion gestorAutenticacion;
    private final ImportadorCandidatos importadorCandidatos;

    public CandidatoController(
            GestorAutenticacion gestorAutenticacion,
            ImportadorCandidatos importadorCandidatos) {
        this.gestorAutenticacion = gestorAutenticacion;
        this.importadorCandidatos = importadorCandidatos;
    }

    @PostMapping("/auth/candidato")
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

    @PostMapping(value = "/candidatos/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResultadoImportacionDTO importarCandidatos(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ReglaNegocioException("Debe adjuntar un archivo CSV no vacío");
        }

        Path archivoTemporal = null;
        try {
            archivoTemporal = Files.createTempFile("candidatos-", ".csv");
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, archivoTemporal, StandardCopyOption.REPLACE_EXISTING);
            }
            return importadorCandidatos.importarCandidatos(archivoTemporal.toFile());
        } catch (IOException ex) {
            throw new IllegalStateException("Error al procesar el archivo CSV recibido", ex);
        } finally {
            if (archivoTemporal != null) {
                try {
                    Files.deleteIfExists(archivoTemporal);
                } catch (IOException ignored) {
                    // Limpieza best-effort del archivo temporal
                }
            }
        }
    }
}
