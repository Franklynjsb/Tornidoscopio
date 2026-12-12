package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICandidatoDAO;
import com.tornidoscopio.tp.dominio.Candidato;
import com.tornidoscopio.tp.dominio.Genero;
import com.tornidoscopio.tp.dominio.TipoDocumento;
import com.tornidoscopio.tp.dto.ResultadoImportacionDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Servicio encargado del Caso de Uso CU006 (Importar Candidatos).
 */
@Service
public class ImportadorCandidatos {

    private static final int CANTIDAD_COLUMNAS = 11;
    private static final String SEPARADOR_CSV = ";";
    private static final String UTF8_BOM = "\uFEFF";

    // ImportadorCandidatos "1" --> "1" ICandidatoDAO
    private final ICandidatoDAO candidatoDAO;

    @Autowired
    public ImportadorCandidatos(ICandidatoDAO candidatoDAO) {
        this.candidatoDAO = candidatoDAO;
    }

    @Transactional
    public ResultadoImportacionDTO importarCandidatos(File a) {
        if (a == null || !a.exists() || !a.isFile()) {
            throw new ReglaNegocioException("El archivo CSV de candidatos no existe o no es válido");
        }

        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;

        try (BufferedReader reader = Files.newBufferedReader(a.toPath(), StandardCharsets.UTF_8)) {
            String cabecera = reader.readLine();
            if (cabecera == null) {
                throw new ReglaNegocioException("El archivo CSV está vacío");
            }
            if (cabecera.startsWith(UTF8_BOM)) {
                cabecera = cabecera.substring(1);
            }
            if (cabecera.isBlank()) {
                throw new ReglaNegocioException("El archivo CSV no contiene cabecera");
            }

            String linea;
            int nroLinea = 1;
            while ((linea = reader.readLine()) != null) {
                nroLinea++;
                if (linea.isBlank()) {
                    continue;
                }

                String[] columnas = linea.split(SEPARADOR_CSV, -1);
                if (columnas.length != CANTIDAD_COLUMNAS) {
                    throw new ReglaNegocioException(
                            "Formato inválido en la línea " + nroLinea + ": se esperaban "
                                    + CANTIDAD_COLUMNAS + " columnas separadas por ';'");
                }

                FilaCandidatoCsv fila = parsearFila(columnas, nroLinea);
                Candidato existente = candidatoDAO.buscarPorNroCandidato(fila.nroCandidato);

                if (fila.eliminado) {
                    if (existente != null && !Boolean.TRUE.equals(existente.getEliminado())) {
                        candidatoDAO.eliminar(fila.nroCandidato);
                        eliminados++;
                    }
                    continue;
                }

                if (existente == null) {
                    Candidato nuevo = Candidato.builder()
                            .nroCandidato(fila.nroCandidato)
                            .apellido(fila.apellido)
                            .nombre(fila.nombre)
                            .nroDocumento(fila.nroDocumento)
                            .tipoDocumento(fila.tipoDocumento)
                            .fechaNacimiento(fila.fechaNacimiento)
                            .genero(fila.genero)
                            .nacionalidad(fila.nacionalidad)
                            .email(fila.email)
                            .escolaridad(fila.escolaridad)
                            .eliminado(false)
                            .build();
                    candidatoDAO.crear(nuevo);
                    creados++;
                } else {
                    existente.setApellido(fila.apellido);
                    existente.setNombre(fila.nombre);
                    existente.setNroDocumento(fila.nroDocumento);
                    existente.setTipoDocumento(fila.tipoDocumento);
                    existente.setFechaNacimiento(fila.fechaNacimiento);
                    existente.setGenero(fila.genero);
                    existente.setNacionalidad(fila.nacionalidad);
                    existente.setEmail(fila.email);
                    existente.setEscolaridad(fila.escolaridad);
                    existente.setEliminado(false);
                    candidatoDAO.modificar(existente);
                    actualizados++;
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer el archivo CSV de candidatos", ex);
        }

        return ResultadoImportacionDTO.builder()
                .candidatosCreados(creados)
                .candidatosActualizados(actualizados)
                .candidatosEliminados(eliminados)
                .build();
    }

    private FilaCandidatoCsv parsearFila(String[] columnas, int nroLinea) {
        Long nroCandidato = parsearLong(columnas[0], "Nro candidato", nroLinea);
        String apellido = exigirTexto(columnas[1], "Apellido", nroLinea);
        String nombre = exigirTexto(columnas[2], "Nombre", nroLinea);
        String nroDocumento = exigirTexto(columnas[3], "Nro documento", nroLinea);
        TipoDocumento tipoDocumento = parsearTipoDocumento(columnas[4], nroLinea);
        LocalDate fechaNacimiento = parsearFecha(columnas[5], nroLinea);
        Genero genero = parsearGenero(columnas[6], nroLinea);
        String nacionalidad = exigirTexto(columnas[7], "Nacionalidad", nroLinea);
        String email = exigirTexto(columnas[8], "Email", nroLinea);
        String escolaridad = exigirTexto(columnas[9], "Escolaridad", nroLinea);
        boolean eliminado = parsearBooleano(columnas[10], "Eliminado", nroLinea);

        return new FilaCandidatoCsv(
                nroCandidato, apellido, nombre, nroDocumento, tipoDocumento,
                fechaNacimiento, genero, nacionalidad, email, escolaridad, eliminado);
    }

    private Long parsearLong(String valor, String campo, int nroLinea) {
        String limpio = exigirTexto(valor, campo, nroLinea);
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException ex) {
            throw new ReglaNegocioException("Valor numérico inválido en '" + campo + "' (línea " + nroLinea + ")");
        }
    }

    private String exigirTexto(String valor, String campo, int nroLinea) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException("El campo '" + campo + "' es obligatorio (línea " + nroLinea + ")");
        }
        return valor.trim();
    }

    private TipoDocumento parsearTipoDocumento(String valor, int nroLinea) {
        String limpio = exigirTexto(valor, "Tipo documento", nroLinea).toUpperCase();
        try {
            return TipoDocumento.valueOf(limpio);
        } catch (IllegalArgumentException ex) {
            throw new ReglaNegocioException("Tipo de documento inválido en línea " + nroLinea + ": " + limpio);
        }
    }

    private LocalDate parsearFecha(String valor, int nroLinea) {
        String limpio = exigirTexto(valor, "Fecha de nacimiento", nroLinea);
        try {
            return LocalDate.parse(limpio);
        } catch (DateTimeParseException ex) {
            throw new ReglaNegocioException(
                    "Fecha de nacimiento inválida en línea " + nroLinea + " (formato esperado aaaa-mm-dd)");
        }
    }

    private Genero parsearGenero(String valor, int nroLinea) {
        String limpio = exigirTexto(valor, "Género", nroLinea).toUpperCase();
        try {
            return Genero.valueOf(limpio);
        } catch (IllegalArgumentException ex) {
            throw new ReglaNegocioException("Género inválido en línea " + nroLinea + ": " + limpio);
        }
    }

    private boolean parsearBooleano(String valor, String campo, int nroLinea) {
        String limpio = exigirTexto(valor, campo, nroLinea);
        if ("true".equalsIgnoreCase(limpio)) {
            return true;
        }
        if ("false".equalsIgnoreCase(limpio)) {
            return false;
        }
        throw new ReglaNegocioException("Valor booleano inválido en '" + campo + "' (línea " + nroLinea + ")");
    }

    private record FilaCandidatoCsv(
            Long nroCandidato,
            String apellido,
            String nombre,
            String nroDocumento,
            TipoDocumento tipoDocumento,
            LocalDate fechaNacimiento,
            Genero genero,
            String nacionalidad,
            String email,
            String escolaridad,
            boolean eliminado) {
    }
}
