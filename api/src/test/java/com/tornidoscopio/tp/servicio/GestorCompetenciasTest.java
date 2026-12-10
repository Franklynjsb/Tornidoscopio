package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICompetenciaDAO;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dto.CompetenciaDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GestorCompetenciasTest {

    @Mock
    private ICompetenciaDAO competenciaDAO;

    @InjectMocks
    private GestorCompetencias gestorCompetencias;

    @Test
    @DisplayName("buscar mapea competencias activas a CompetenciaDTO")
    void buscar_mapeaCorrectamente() {
        Competencia c = Competencia.builder()
                .id(1L)
                .codigo("CMP-001")
                .nombre("TRABAJO EN EQUIPO")
                .descripcion("COLABORACIÓN ACTIVA.")
                .activo(true)
                .build();

        when(competenciaDAO.buscar("EQUIPO")).thenReturn(List.of(c));

        List<CompetenciaDTO> resultado = gestorCompetencias.buscar("EQUIPO");

        assertEquals(1, resultado.size());
        CompetenciaDTO dto = resultado.get(0);
        assertEquals(1L, dto.getId());
        assertEquals("CMP-001", dto.getCodigo());
        assertEquals("TRABAJO EN EQUIPO", dto.getNombre());
        assertEquals("COLABORACIÓN ACTIVA.", dto.getDescripcion());
        verify(competenciaDAO).buscar("EQUIPO");
    }

    @Test
    @DisplayName("CU013 Flujo 2.A - alta rechaza DTO nulo detallando omisión")
    void alta_dtoNulo_lanzaExcepcionOmisiones() {
        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(null)
        );

        assertEquals("OMISIONES", ex.getCodigo());
        assertNotNull(ex.getDetalles());
        assertFalse(ex.getDetalles().isEmpty());
        verify(competenciaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU013 Flujo 2.A - alta rechaza campos obligatorios vacíos detallando TODAS las omisiones")
    void alta_camposVacios_lanzaTodasLasOmisiones() {
        CompetenciaDTO dto = CompetenciaDTO.builder()
                .codigo("   ")
                .nombre(null)
                .descripcion("")
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(dto)
        );

        assertEquals("OMISIONES", ex.getCodigo());
        assertNotNull(ex.getDetalles());
        assertEquals(3, ex.getDetalles().size());
        verify(competenciaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU013 - alta rechaza código o nombre que exceden la longitud máxima")
    void alta_longitudExcedida_lanzaExcepcion() {
        CompetenciaDTO dto = CompetenciaDTO.builder()
                .codigo("C".repeat(51))
                .nombre("N".repeat(151))
                .descripcion("DESCRIPCIÓN VÁLIDA")
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(dto)
        );

        assertEquals("LONGITUD_MAXIMA", ex.getCodigo());
        assertEquals(2, ex.getDetalles().size());
        verify(competenciaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU013 Flujo 2.B - alta rechaza si el código ya existe (case-insensitive)")
    void alta_codigoDuplicado_lanzaExcepcion() {
        Competencia existente = Competencia.builder()
                .id(1L)
                .codigo("CMP-001")
                .nombre("TRABAJO EN EQUIPO")
                .descripcion("DESC")
                .activo(true)
                .build();

        when(competenciaDAO.buscar("")).thenReturn(List.of(existente));

        CompetenciaDTO nueva = CompetenciaDTO.builder()
                .codigo("  cmp-001 ")
                .nombre("INNOVACIÓN")
                .descripcion("GENERAR IDEAS NUEVAS")
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(nueva)
        );

        assertEquals("COMPETENCIA_DUPLICADA", ex.getCodigo());
        assertTrue(ex.getMessage().contains("CMP-001"));
        verify(competenciaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU013 Flujo 2.B - alta rechaza si el nombre ya existe (case-insensitive)")
    void alta_nombreDuplicado_lanzaExcepcion() {
        Competencia existente = Competencia.builder()
                .id(2L)
                .codigo("CMP-002")
                .nombre("LIDERAZGO")
                .descripcion("DESC")
                .activo(true)
                .build();

        when(competenciaDAO.buscar("")).thenReturn(List.of(existente));

        CompetenciaDTO nueva = CompetenciaDTO.builder()
                .codigo("CMP-099")
                .nombre(" liderazgo ")
                .descripcion("GUIAR EQUIPOS")
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(nueva)
        );

        assertEquals("COMPETENCIA_DUPLICADA", ex.getCodigo());
        assertTrue(ex.getMessage().contains("LIDERAZGO"));
        verify(competenciaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU013 Flujo 2.B - alta indica ambos cuando código y nombre ya existen")
    void alta_codigoYNombreDuplicados_indicaAmbos() {
        Competencia existente = Competencia.builder()
                .id(2L)
                .codigo("CMP-002")
                .nombre("LIDERAZGO")
                .descripcion("DESC")
                .activo(true)
                .build();

        when(competenciaDAO.buscar("")).thenReturn(List.of(existente));

        CompetenciaDTO nueva = CompetenciaDTO.builder()
                .codigo("cmp-002")
                .nombre("liderazgo")
                .descripcion("GUIAR EQUIPOS")
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(nueva)
        );

        assertEquals("COMPETENCIA_DUPLICADA", ex.getCodigo());
        assertTrue(ex.getMessage().contains("CMP-002"));
        assertTrue(ex.getMessage().contains("LIDERAZGO"));
        verify(competenciaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU013 Paso 3 - alta válida normaliza a mayúsculas, setea activo = true y persiste")
    void alta_datosValidos_persisteCompetenciaActivaEnMayusculas() {
        when(competenciaDAO.buscar("")).thenReturn(List.of());
        doAnswer(invocation -> {
            Competencia c = invocation.getArgument(0);
            c.setId(42L);
            return null;
        }).when(competenciaDAO).crear(any(Competencia.class));

        CompetenciaDTO nueva = CompetenciaDTO.builder()
                .codigo("  cmp-010 ")
                .nombre(" pensamiento analítico ")
                .descripcion(" capacidad de analizar datos complejos. ")
                .build();

        gestorCompetencias.alta(nueva);

        assertEquals(42L, nueva.getId());
        assertEquals("CMP-010", nueva.getCodigo());
        assertEquals("PENSAMIENTO ANALÍTICO", nueva.getNombre());
        assertEquals("CAPACIDAD DE ANALIZAR DATOS COMPLEJOS.", nueva.getDescripcion());

        ArgumentCaptor<Competencia> captor = ArgumentCaptor.forClass(Competencia.class);
        verify(competenciaDAO).crear(captor.capture());

        Competencia persistida = captor.getValue();
        assertTrue(persistida.getActivo());
        assertEquals("CMP-010", persistida.getCodigo());
        assertEquals("PENSAMIENTO ANALÍTICO", persistida.getNombre());
        assertEquals("CAPACIDAD DE ANALIZAR DATOS COMPLEJOS.", persistida.getDescripcion());
    }
}
