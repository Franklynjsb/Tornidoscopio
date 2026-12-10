package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICompetenciaDAO;
import com.tornidoscopio.tp.dao.IFactorDAO;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dominio.Factor;
import com.tornidoscopio.tp.dto.FactorDTO;
import com.tornidoscopio.tp.excepciones.EntidadNoEncontradaException;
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
class GestorFactoresTest {

    @Mock
    private IFactorDAO factorDAO;

    @Mock
    private ICompetenciaDAO competenciaDAO;

    @InjectMocks
    private GestorFactores gestorFactores;

    @Test
    @DisplayName("buscar mapea factores activos con su competencia a FactorDTO")
    void buscar_mapeaCorrectamente() {
        Competencia comp = Competencia.builder().id(1L).nombre("TRABAJO EN EQUIPO").activo(true).build();
        Factor factor = Factor.builder()
                .id(10L)
                .nombre("SINERGIA DE EQUIPO")
                .descripcion("APORTE AL CLIMA GRUPAL.")
                .nroOrden(2)
                .activo(true)
                .competencia(comp)
                .build();

        when(factorDAO.buscar("SINERGIA")).thenReturn(List.of(factor));

        List<FactorDTO> resultado = gestorFactores.buscar("SINERGIA");

        assertEquals(1, resultado.size());
        FactorDTO dto = resultado.get(0);
        assertEquals(10L, dto.getId());
        assertEquals("SINERGIA DE EQUIPO", dto.getNombre());
        assertEquals("APORTE AL CLIMA GRUPAL.", dto.getDescripcion());
        assertEquals(2, dto.getNroOrden());
        assertEquals(1L, dto.getIdCompetencia());
        assertEquals("TRABAJO EN EQUIPO", dto.getNombreCompetencia());
        verify(factorDAO).buscar("SINERGIA");
    }

    @Test
    @DisplayName("CU017 Flujo 2.A - alta rechaza DTO nulo")
    void alta_dtoNulo_lanzaExcepcionOmisiones() {
        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(null)
        );

        assertEquals("OMISIONES", ex.getCodigo());
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 Flujo 2.A - alta rechaza campos obligatorios faltantes detallando TODAS las omisiones")
    void alta_camposVacios_lanzaTodasLasOmisiones() {
        FactorDTO dto = FactorDTO.builder()
                .nombre("  ")
                .descripcion(null)
                .idCompetencia(null)
                .nroOrden(null)
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(dto)
        );

        assertEquals("OMISIONES", ex.getCodigo());
        assertNotNull(ex.getDetalles());
        assertEquals(4, ex.getDetalles().size());
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 - alta rechaza nroOrden menor o igual a 0")
    void alta_nroOrdenNoPositivo_lanzaExcepcion() {
        FactorDTO dto = FactorDTO.builder()
                .nombre("EMPATÍA")
                .descripcion("DESC")
                .idCompetencia(1L)
                .nroOrden(0)
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(dto)
        );

        assertEquals("NRO_ORDEN_INVALIDO", ex.getCodigo());
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 - alta rechaza nombre que supera la longitud máxima de 150 caracteres")
    void alta_nombreExcedeLongitudMaxima_lanzaExcepcion() {
        FactorDTO dto = FactorDTO.builder()
                .nombre("F".repeat(151))
                .descripcion("DESC VÁLIDA")
                .idCompetencia(1L)
                .nroOrden(1)
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(dto)
        );

        assertEquals("LONGITUD_MAXIMA", ex.getCodigo());
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 Flujo 2.B - alta permite crear factor si el único con igual nombre está inactivo")
    void alta_nombreSoloEnFactorInactivo_permiteCrear() {
        Competencia comp = Competencia.builder().id(1L).nombre("TRABAJO EN EQUIPO").activo(true).build();
        Factor inactivo = Factor.builder()
                .id(12L)
                .nombre("INTEGRACIÓN MULTICULTURAL")
                .nroOrden(3)
                .activo(false)
                .competencia(comp)
                .build();

        when(competenciaDAO.buscarPorId(1L)).thenReturn(comp);
        when(factorDAO.buscar("INTEGRACIÓN MULTICULTURAL")).thenReturn(List.of(inactivo));
        when(factorDAO.buscarPorCompetencia(1L)).thenReturn(List.of());
        doAnswer(invocation -> {
            Factor f = invocation.getArgument(0);
            f.setId(88L);
            return null;
        }).when(factorDAO).crear(any(Factor.class));

        FactorDTO nuevo = FactorDTO.builder()
                .nombre("integración multicultural")
                .descripcion("adaptación a equipos distribuidos.")
                .idCompetencia(1L)
                .nroOrden(4)
                .build();

        gestorFactores.alta(nuevo);

        assertEquals(88L, nuevo.getId());
        verify(factorDAO).crear(any(Factor.class));
    }

    @Test
    @DisplayName("CU017 - alta rechaza si la competencia seleccionada no existe o está inactiva")
    void alta_competenciaInexistenteOInactiva_lanzaEntidadNoEncontrada() {
        when(competenciaDAO.buscarPorId(99L)).thenReturn(null);

        FactorDTO dtoInexistente = FactorDTO.builder()
                .nombre("ADAPTABILIDAD")
                .descripcion("FLEXIBILIDAD ANTE CAMBIOS.")
                .idCompetencia(99L)
                .nroOrden(1)
                .build();

        assertThrows(EntidadNoEncontradaException.class, () -> gestorFactores.alta(dtoInexistente));

        Competencia inactiva = Competencia.builder().id(7L).nombre("NEGOCIACIÓN").activo(false).build();
        when(competenciaDAO.buscarPorId(7L)).thenReturn(inactiva);

        FactorDTO dtoInactiva = FactorDTO.builder()
                .nombre("ADAPTABILIDAD")
                .descripcion("FLEXIBILIDAD ANTE CAMBIOS.")
                .idCompetencia(7L)
                .nroOrden(1)
                .build();

        assertThrows(EntidadNoEncontradaException.class, () -> gestorFactores.alta(dtoInactiva));
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 Flujo 2.B - alta rechaza si ya existe otro factor activo con el mismo nombre")
    void alta_nombreDuplicado_lanzaExcepcion() {
        Competencia comp = Competencia.builder().id(1L).nombre("TRABAJO EN EQUIPO").activo(true).build();
        Factor existente = Factor.builder()
                .id(5L)
                .nombre("ESCUCHA ACTIVA")
                .nroOrden(2)
                .activo(true)
                .competencia(Competencia.builder().id(4L).nombre("COMUNICACIÓN").activo(true).build())
                .build();

        when(competenciaDAO.buscarPorId(1L)).thenReturn(comp);
        when(factorDAO.buscar("ESCUCHA ACTIVA")).thenReturn(List.of(existente));

        FactorDTO nuevo = FactorDTO.builder()
                .nombre("  escucha activa ")
                .descripcion("ATENCIÓN AL INTERLOCUTOR.")
                .idCompetencia(1L)
                .nroOrden(3)
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(nuevo)
        );

        assertEquals("FACTOR_DUPLICADO", ex.getCodigo());
        assertTrue(ex.getMessage().contains("ESCUCHA ACTIVA"));
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 Flujo 2.C - alta rechaza si el nroOrden ya existe para la competencia seleccionada")
    void alta_nroOrdenDuplicadoEnCompetencia_lanzaExcepcion() {
        Competencia comp = Competencia.builder().id(1L).nombre("TRABAJO EN EQUIPO").activo(true).build();
        Factor existenteEnComp = Factor.builder()
                .id(1L)
                .nombre("COOPERACIÓN INTERPERSONAL")
                .nroOrden(1)
                .activo(true)
                .competencia(comp)
                .build();

        when(competenciaDAO.buscarPorId(1L)).thenReturn(comp);
        when(factorDAO.buscar("COMPROMISO GRUPAL")).thenReturn(List.of());
        when(factorDAO.buscarPorCompetencia(1L)).thenReturn(List.of(existenteEnComp));

        FactorDTO nuevo = FactorDTO.builder()
                .nombre("Compromiso grupal")
                .descripcion("Alineación con los objetivos comunes.")
                .idCompetencia(1L)
                .nroOrden(1)
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(nuevo)
        );

        assertEquals("ORDEN_DUPLICADO", ex.getCodigo());
        verify(factorDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU017 Paso 3 - alta válida normaliza a mayúsculas, asocia competencia, setea activo = true y persiste")
    void alta_datosValidos_persisteFactorActivoEnMayusculas() {
        Competencia comp = Competencia.builder()
                .id(2L)
                .codigo("CMP-002")
                .nombre("LIDERAZGO")
                .activo(true)
                .build();
        Factor factorExistenteOrden1 = Factor.builder()
                .id(3L)
                .nombre("VISIÓN Y DIRECCIÓN")
                .nroOrden(1)
                .activo(true)
                .competencia(comp)
                .build();

        when(competenciaDAO.buscarPorId(2L)).thenReturn(comp);
        when(factorDAO.buscar("MENTORÍA TÉCNICA")).thenReturn(List.of());
        when(factorDAO.buscarPorCompetencia(2L)).thenReturn(List.of(factorExistenteOrden1));
        doAnswer(invocation -> {
            Factor f = invocation.getArgument(0);
            f.setId(55L);
            return null;
        }).when(factorDAO).crear(any(Factor.class));

        FactorDTO nuevo = FactorDTO.builder()
                .nombre("  mentoría técnica ")
                .descripcion(" acompañamiento en el crecimiento profesional del equipo. ")
                .idCompetencia(2L)
                .nroOrden(3)
                .build();

        gestorFactores.alta(nuevo);

        assertEquals(55L, nuevo.getId());
        assertEquals("MENTORÍA TÉCNICA", nuevo.getNombre());
        assertEquals("ACOMPAÑAMIENTO EN EL CRECIMIENTO PROFESIONAL DEL EQUIPO.", nuevo.getDescripcion());
        assertEquals("LIDERAZGO", nuevo.getNombreCompetencia());

        ArgumentCaptor<Factor> captor = ArgumentCaptor.forClass(Factor.class);
        verify(factorDAO).crear(captor.capture());

        Factor persistido = captor.getValue();
        assertTrue(persistido.getActivo());
        assertEquals("MENTORÍA TÉCNICA", persistido.getNombre());
        assertEquals("ACOMPAÑAMIENTO EN EL CRECIMIENTO PROFESIONAL DEL EQUIPO.", persistido.getDescripcion());
        assertEquals(3, persistido.getNroOrden());
        assertSame(comp, persistido.getCompetencia());
    }
}
