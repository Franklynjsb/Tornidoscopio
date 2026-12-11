package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICompetenciaDAO;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dto.CompetenciaDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class GestorCompetencias {

    // Longitudes máximas según esquema_capital.sql (competencia.codigo VARCHAR(50), competencia.nombre VARCHAR(150)).
    private static final int LONGITUD_MAXIMA_CODIGO = 50;
    private static final int LONGITUD_MAXIMA_NOMBRE = 150;

    // GestorCompetencias "1" --> "1" ICompetenciaDAO
    private ICompetenciaDAO competenciaDAO;
    // GestorCompetencias "1" --> "1" IAuditor
    private IAuditor auditor;

    public GestorCompetencias(ICompetenciaDAO competenciaDAO) {
        this.competenciaDAO = competenciaDAO;
    }

    // CU021 - Carga inicial de Competencias para el selector
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> buscar(String criterios) {
        List<Competencia> listaCompetencias = competenciaDAO.buscar(criterios);
        List<CompetenciaDTO> listaCompetenciaDTO = new ArrayList<>();

        for (Competencia c : listaCompetencias) {
            CompetenciaDTO compeDTO = armarCompetenciaDTO(c);
            listaCompetenciaDTO.add(compeDTO);
        }

        return listaCompetenciaDTO;
    }

    /**
     * CU013 - Dar de alta Competencia.
     * Valida omisiones (2.A), longitudes máximas y duplicados de código/nombre (2.B),
     * normaliza literales a mayúsculas y persiste la competencia con activo = true.
     */
    @Transactional
    public void alta(CompetenciaDTO dto) {
        // ---- Flujo Alternativo 2.A: omisiones de datos obligatorios ----
        if (dto == null) {
            throw new ReglaNegocioException(
                    "OMISIONES",
                    "Faltan datos obligatorios",
                    List.of("Debe ingresar los datos de la competencia")
            );
        }

        List<String> omisiones = new ArrayList<>();
        if (dto.getCodigo() == null || dto.getCodigo().isBlank()) {
            omisiones.add("Debe ingresar el código de la competencia");
        }
        if (dto.getNombre() == null || dto.getNombre().isBlank()) {
            omisiones.add("Debe ingresar el nombre de la competencia");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            omisiones.add("Debe ingresar la descripción de la competencia");
        }

        if (!omisiones.isEmpty()) {
            throw new ReglaNegocioException("OMISIONES", "Faltan datos obligatorios", omisiones);
        }

        // ---- Validación de longitudes máximas según esquema SQL ----
        String codigoNormalizado = dto.getCodigo().trim().toUpperCase();
        String nombreNormalizado = dto.getNombre().trim().toUpperCase();

        List<String> excedidos = new ArrayList<>();
        if (codigoNormalizado.length() > LONGITUD_MAXIMA_CODIGO) {
            excedidos.add("El código de la competencia no puede superar los "
                    + LONGITUD_MAXIMA_CODIGO + " caracteres");
        }
        if (nombreNormalizado.length() > LONGITUD_MAXIMA_NOMBRE) {
            excedidos.add("El nombre de la competencia no puede superar los "
                    + LONGITUD_MAXIMA_NOMBRE + " caracteres");
        }
        if (!excedidos.isEmpty()) {
            throw new ReglaNegocioException(
                    "LONGITUD_MAXIMA",
                    "Uno o más campos superan la longitud máxima",
                    excedidos
            );
        }

        // ---- Flujo Alternativo 2.B: código y/o nombre ya existen (case-insensitive) ----
        List<Competencia> existentes = competenciaDAO.buscar("");
        boolean codigoExiste = false;
        boolean nombreExiste = false;

        if (existentes != null) {
            for (Competencia existente : existentes) {
                if (existente.getCodigo() != null
                        && existente.getCodigo().trim().equalsIgnoreCase(codigoNormalizado)) {
                    codigoExiste = true;
                }
                if (existente.getNombre() != null
                        && existente.getNombre().trim().equalsIgnoreCase(nombreNormalizado)) {
                    nombreExiste = true;
                }
            }
        }

        if (codigoExiste || nombreExiste) {
            String mensaje;
            if (codigoExiste && nombreExiste) {
                mensaje = "Ya existe una competencia con el código \"" + codigoNormalizado
                        + "\" y el nombre \"" + nombreNormalizado + "\".";
            } else if (codigoExiste) {
                mensaje = "Ya existe una competencia con el código \"" + codigoNormalizado + "\".";
            } else {
                mensaje = "Ya existe una competencia con el nombre \"" + nombreNormalizado + "\".";
            }
            throw new ReglaNegocioException("COMPETENCIA_DUPLICADA", mensaje, null);
        }

        // ---- Paso 3: persistir la nueva competencia con activo = true ----
        Competencia nuevaCompetencia = mapearCompetencia(dto);
        competenciaDAO.crear(nuevaCompetencia);

        dto.setId(nuevaCompetencia.getId());
        dto.setCodigo(nuevaCompetencia.getCodigo());
        dto.setNombre(nuevaCompetencia.getNombre());
        dto.setDescripcion(nuevaCompetencia.getDescripcion());
    }

    public void modificar(CompetenciaDTO dto) {
    }

    public void eliminar(Long id) {
    }

    private CompetenciaDTO armarCompetenciaDTO(Competencia c) {
        return new CompetenciaDTO(c.getId(), c.getCodigo(), c.getNombre(), c.getDescripcion());
    }

    // CU013 - Paso 3: mapea el DTO a entidad normalizando literales a mayúsculas
    private Competencia mapearCompetencia(CompetenciaDTO dto) {
        return Competencia.builder()
                .codigo(dto.getCodigo().trim().toUpperCase())
                .nombre(dto.getNombre().trim().toUpperCase())
                .descripcion(dto.getDescripcion().trim().toUpperCase())
                .activo(true)
                .build();
    }
}
