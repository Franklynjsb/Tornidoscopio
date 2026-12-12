package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICompetenciaDAO;
import com.tornidoscopio.tp.dao.IFactorDAO;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dominio.Factor;
import com.tornidoscopio.tp.dto.FactorDTO;
import com.tornidoscopio.tp.excepciones.EntidadNoEncontradaException;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class GestorFactores {

    // Longitud máxima según esquema_capital.sql (factor.nombre VARCHAR(150)).
    private static final int LONGITUD_MAXIMA_NOMBRE = 150;

    // GestorFactores "1" --> "1" IFactorDAO
    private IFactorDAO factorDAO;
    // GestorFactores "1" --> "1" ICompetenciaDAO (necesario en CU017 para asociar la competencia)
    private ICompetenciaDAO competenciaDAO;
    // GestorFactores "1" --> "1" IAuditor
    private IAuditor auditor;

    public GestorFactores(IFactorDAO factorDAO, ICompetenciaDAO competenciaDAO) {
        this.factorDAO = factorDAO;
        this.competenciaDAO = competenciaDAO;
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscar(String criterios) {
        List<Factor> listaFactores = factorDAO.buscar(criterios);
        List<FactorDTO> listaFactorDTO = new ArrayList<>();

        for (Factor f : listaFactores) {
            FactorDTO facDTO = armarFactorDTO(f);
            listaFactorDTO.add(facDTO);
        }

        return listaFactorDTO;
    }

    // CU021 - Selección de Competencia -> carga los Factores de esa Competencia
    @Transactional(readOnly = true)
    public List<FactorDTO> buscarPorCompetencia(Long idCompetencia) {
        List<Factor> listaFactores = factorDAO.buscarPorCompetencia(idCompetencia);
        List<FactorDTO> listaFactorDTO = new ArrayList<>();

        for (Factor f : listaFactores) {
            FactorDTO facDTO = armarFactorDTO(f);
            listaFactorDTO.add(facDTO);
        }

        return listaFactorDTO;
    }

    /**
     * CU017 - Dar de alta Factor.
     * Valida omisiones (2.A), existencia de competencia activa, nombre duplicado (2.B),
     * número de orden repetido en la competencia (2.C), normaliza literales a mayúsculas
     * y persiste el factor con activo = true.
     */
    @Transactional
    public void alta(FactorDTO dto) {
        // ---- Flujo Alternativo 2.A: omisiones de datos obligatorios ----
        if (dto == null) {
            throw new ReglaNegocioException(
                    "OMISIONES",
                    "Faltan datos obligatorios",
                    List.of("Debe ingresar los datos del factor")
            );
        }

        List<String> omisiones = new ArrayList<>();
        if (dto.getNombre() == null || dto.getNombre().isBlank()) {
            omisiones.add("Debe ingresar el nombre del factor");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            omisiones.add("Debe ingresar la descripción del factor");
        }
        if (dto.getIdCompetencia() == null) {
            omisiones.add("Debe seleccionar la competencia del factor");
        }
        if (dto.getNroOrden() == null) {
            omisiones.add("Debe ingresar el número de orden del factor");
        }

        if (!omisiones.isEmpty()) {
            throw new ReglaNegocioException("OMISIONES", "Faltan datos obligatorios", omisiones);
        }

        if (dto.getNroOrden() <= 0) {
            throw new ReglaNegocioException(
                    "NRO_ORDEN_INVALIDO",
                    "El número de orden del factor debe ser mayor a 0",
                    null
            );
        }

        // ---- Validación de longitud máxima según esquema SQL ----
        String nombreNormalizado = dto.getNombre().trim().toUpperCase();
        if (nombreNormalizado.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new ReglaNegocioException(
                    "LONGITUD_MAXIMA",
                    "Uno o más campos superan la longitud máxima",
                    List.of("El nombre del factor no puede superar los "
                            + LONGITUD_MAXIMA_NOMBRE + " caracteres")
            );
        }

        // ---- Verificar que la competencia exista y esté activa ----
        Competencia competencia = competenciaDAO.buscarPorId(dto.getIdCompetencia());
        if (competencia == null || !Boolean.TRUE.equals(competencia.getActivo())) {
            throw new EntidadNoEncontradaException(
                    "No se encontró una competencia activa con el ID " + dto.getIdCompetencia()
            );
        }

        // ---- Flujo Alternativo 2.B: ya existe otro factor activo con el mismo nombre (case-insensitive) ----
        List<Factor> factoresExistentes = factorDAO.buscar(nombreNormalizado);
        boolean nombreYaExiste = factoresExistentes != null && factoresExistentes.stream()
                .anyMatch(f -> !Boolean.FALSE.equals(f.getActivo())
                        && f.getNombre() != null
                        && f.getNombre().trim().equalsIgnoreCase(nombreNormalizado));
        if (nombreYaExiste) {
            throw new ReglaNegocioException(
                    "FACTOR_DUPLICADO",
                    "Ya existe un factor activo con el nombre \"" + nombreNormalizado + "\".",
                    null
            );
        }

        // ---- Flujo Alternativo 2.C: el número de orden ya existe para la competencia seleccionada ----
        List<Factor> factoresDeCompetencia = factorDAO.buscarPorCompetencia(dto.getIdCompetencia());
        boolean ordenYaExiste = factoresDeCompetencia != null && factoresDeCompetencia.stream()
                .anyMatch(f -> !Boolean.FALSE.equals(f.getActivo())
                        && dto.getNroOrden().equals(f.getNroOrden()));
        if (ordenYaExiste) {
            throw new ReglaNegocioException(
                    "ORDEN_DUPLICADO",
                    "Ya existe un factor con el número de orden " + dto.getNroOrden()
                            + " para la competencia seleccionada.",
                    null
            );
        }

        // ---- Paso 3: persistir el nuevo factor con activo = true ----
        Factor nuevoFactor = mapearFactor(dto);
        factorDAO.crear(nuevoFactor);

        dto.setId(nuevoFactor.getId());
        dto.setNombre(nuevoFactor.getNombre());
        dto.setDescripcion(nuevoFactor.getDescripcion());
        dto.setNombreCompetencia(competencia.getNombre());
    }

    public void modificar(FactorDTO dto) {
    }

    public void eliminar(Long id) {
    }

    private FactorDTO armarFactorDTO(Factor f) {
        return new FactorDTO(
                f.getId(),
                f.getNombre(),
                f.getDescripcion(),
                f.getNroOrden(),
                f.getCompetencia().getId(),
                f.getCompetencia().getNombre());
    }

    // CU017 - Paso 3: mapea el DTO a entidad normalizando literales a mayúsculas
    private Factor mapearFactor(FactorDTO dto) {
        Competencia competencia = competenciaDAO.buscarPorId(dto.getIdCompetencia());
        return Factor.builder()
                .nombre(dto.getNombre().trim().toUpperCase())
                .descripcion(dto.getDescripcion().trim().toUpperCase())
                .nroOrden(dto.getNroOrden())
                .activo(true)
                .competencia(competencia)
                .build();
    }
}
