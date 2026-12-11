package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.IItemOpcionDAO;
import com.tornidoscopio.tp.dao.IOpcionRespuestaDAO;
import com.tornidoscopio.tp.dominio.ItemOpcion;
import com.tornidoscopio.tp.dominio.OpcionRespuesta;
import com.tornidoscopio.tp.dto.ItemOpcionDTO;
import com.tornidoscopio.tp.dto.OpcionRespuestaDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.junit.jupiter.api.BeforeEach;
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
class GestorOpcionesRespuestaTest {

    @Mock
    private IOpcionRespuestaDAO opcionRespuestaDAO;

    @Mock
    private IItemOpcionDAO itemOpcionDAO;

    @InjectMocks
    private GestorOpcionesRespuesta gestorOpcionesRespuesta;

    private OpcionRespuesta opcionVF;
    private ItemOpcion itemV;
    private ItemOpcion itemF;

    @BeforeEach
    void setUp() {
        opcionVF = OpcionRespuesta.builder()
                .id(1L)
                .nombre("VERDADERO / FALSO")
                .descripcion("OPCIÓN DICOTÓMICA")
                .activo(true)
                .build();

        itemV = ItemOpcion.builder()
                .id(10L)
                .ordenVisualizacion(1)
                .descripcion("VERDADERO")
                .opcionRespuesta(opcionVF)
                .build();

        itemF = ItemOpcion.builder()
                .id(11L)
                .ordenVisualizacion(2)
                .descripcion("FALSO")
                .opcionRespuesta(opcionVF)
                .build();
    }

    // =========================================================================
    // CU024 - Gestionar Opciones de Respuestas
    // =========================================================================

    @Test
    @DisplayName("CU024 Pasos 3 y 4 - buscar sin criterio retorna todas las opciones con sus ítems")
    void buscar_sinCriterio_retornaTodasLasOpcionesConItems() {
        when(opcionRespuestaDAO.buscar("")).thenReturn(List.of(opcionVF));
        when(itemOpcionDAO.buscarPorOpcion(1L)).thenReturn(List.of(itemV, itemF));

        List<OpcionRespuestaDTO> resultado = gestorOpcionesRespuesta.buscar("");

        assertEquals(1, resultado.size());
        OpcionRespuestaDTO dto = resultado.get(0);
        assertEquals(1L, dto.getId());
        assertEquals("VERDADERO / FALSO", dto.getNombre());
        assertEquals("OPCIÓN DICOTÓMICA", dto.getDescripcion());
        assertEquals(2, dto.getItems().size());
        assertEquals(1, dto.getItems().get(0).getOrdenVisualizacion());
        assertEquals("VERDADERO", dto.getItems().get(0).getDescripcion());
        verify(opcionRespuestaDAO).buscar("");
        verify(itemOpcionDAO).buscarPorOpcion(1L);
    }

    @Test
    @DisplayName("CU024 Pasos 3 y 4 - buscar con criterio delega el filtro 'contiene' al DAO")
    void buscar_conCriterio_filtraYRetornaDTOs() {
        when(opcionRespuestaDAO.buscar("VERDADERO")).thenReturn(List.of(opcionVF));
        when(itemOpcionDAO.buscarPorOpcion(1L)).thenReturn(List.of(itemV, itemF));

        List<OpcionRespuestaDTO> resultado = gestorOpcionesRespuesta.buscar("VERDADERO");

        assertEquals(1, resultado.size());
        assertEquals("VERDADERO / FALSO", resultado.get(0).getNombre());
        verify(opcionRespuestaDAO).buscar("VERDADERO");
    }

    // =========================================================================
    // CU029 - Dar de alta Opción de Respuesta
    // =========================================================================

    @Test
    @DisplayName("CU029 Flujo 2.A - alta informa TODAS las omisiones de datos obligatorios")
    void alta_conCamposVacios_lanzaReglaNegocioConTodasLasOmisiones() {
        OpcionRespuestaDTO vacio = OpcionRespuestaDTO.builder()
                .nombre("   ")
                .descripcion("")
                .items(List.of())
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorOpcionesRespuesta.alta(vacio)
        );

        assertEquals("OMISIONES", ex.getCodigo());
        assertNotNull(ex.getDetalles());
        assertEquals(3, ex.getDetalles().size());
        verify(opcionRespuestaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU029 Flujo 2.A - alta exige al menos 2 ítems y campos completos en cada ítem")
    void alta_conMenosDeDosItemsOItemIncompleto_lanzaOmisiones() {
        OpcionRespuestaDTO unSoloItemIncompleto = OpcionRespuestaDTO.builder()
                .nombre("ESCALA")
                .descripcion("DESC")
                .items(List.of(new ItemOpcionDTO(null, null, "  ")))
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorOpcionesRespuesta.alta(unSoloItemIncompleto)
        );

        assertEquals("OMISIONES", ex.getCodigo());
        assertEquals(3, ex.getDetalles().size());
        verify(opcionRespuestaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU029 Flujo 2.B - alta rechaza si el nombre ya existe")
    void alta_nombreDuplicado_lanzaExcepcion() {
        OpcionRespuestaDTO duplicada = OpcionRespuestaDTO.builder()
                .nombre("  verdadero / falso ")
                .descripcion("Otra descripción")
                .items(List.of(
                        new ItemOpcionDTO(null, 1, "SI"),
                        new ItemOpcionDTO(null, 2, "NO")
                ))
                .build();

        when(opcionRespuestaDAO.buscar("VERDADERO / FALSO")).thenReturn(List.of(opcionVF));

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorOpcionesRespuesta.alta(duplicada)
        );

        assertEquals("OPCION_DUPLICADA", ex.getCodigo());
        verify(opcionRespuestaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU029 Flujo 2.C - alta rechaza si el orden de visualización no es consecutivo desde 1")
    void alta_ordenNoConsecutivo_lanzaExcepcion() {
        when(opcionRespuestaDAO.buscar("ESCALA SALTADA")).thenReturn(List.of());

        OpcionRespuestaDTO conSalto = OpcionRespuestaDTO.builder()
                .nombre("ESCALA SALTADA")
                .descripcion("DESC")
                .items(List.of(
                        new ItemOpcionDTO(null, 1, "BAJO"),
                        new ItemOpcionDTO(null, 3, "ALTO")
                ))
                .build();

        ReglaNegocioException exSalto = assertThrows(
                ReglaNegocioException.class,
                () -> gestorOpcionesRespuesta.alta(conSalto)
        );
        assertEquals("ORDEN_NO_CONSECUTIVO", exSalto.getCodigo());

        OpcionRespuestaDTO empiezaEnDos = OpcionRespuestaDTO.builder()
                .nombre("ESCALA SALTADA")
                .descripcion("DESC")
                .items(List.of(
                        new ItemOpcionDTO(null, 2, "BAJO"),
                        new ItemOpcionDTO(null, 3, "ALTO")
                ))
                .build();

        ReglaNegocioException exInicio = assertThrows(
                ReglaNegocioException.class,
                () -> gestorOpcionesRespuesta.alta(empiezaEnDos)
        );
        assertEquals("ORDEN_NO_CONSECUTIVO", exInicio.getCodigo());

        verify(opcionRespuestaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU029 Flujo 2.D - alta rechaza si la descripción de opción se repite en la lista")
    void alta_descripcionItemRepetida_lanzaExcepcion() {
        when(opcionRespuestaDAO.buscar("ESCALA REPETIDA")).thenReturn(List.of());

        OpcionRespuestaDTO repetida = OpcionRespuestaDTO.builder()
                .nombre("ESCALA REPETIDA")
                .descripcion("DESC")
                .items(List.of(
                        new ItemOpcionDTO(null, 1, "Bueno"),
                        new ItemOpcionDTO(null, 2, "  BUENO ")
                ))
                .build();

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorOpcionesRespuesta.alta(repetida)
        );

        assertEquals("DESCRIPCION_REPETIDA", ex.getCodigo());
        verify(opcionRespuestaDAO, never()).crear(any());
    }

    @Test
    @DisplayName("CU029 Paso 3 - alta válida normaliza a mayúsculas, ordena ítems y persiste correctamente")
    void alta_datosValidos_persisteOpcionYItemsEnMayusculas() {
        when(opcionRespuestaDAO.buscar("ESCALA 3 NIVELES")).thenReturn(List.of());
        doAnswer(invocation -> {
            OpcionRespuesta o = invocation.getArgument(0);
            o.setId(50L);
            return null;
        }).when(opcionRespuestaDAO).crear(any(OpcionRespuesta.class));

        OpcionRespuestaDTO nueva = OpcionRespuestaDTO.builder()
                .nombre("escala 3 niveles")
                .descripcion("bajo, medio y alto")
                .items(List.of(
                        new ItemOpcionDTO(null, 3, "alto"),
                        new ItemOpcionDTO(null, 1, "bajo"),
                        new ItemOpcionDTO(null, 2, "medio")
                ))
                .build();

        gestorOpcionesRespuesta.alta(nueva);

        assertEquals(50L, nueva.getId());
        assertEquals("ESCALA 3 NIVELES", nueva.getNombre());

        ArgumentCaptor<OpcionRespuesta> captor = ArgumentCaptor.forClass(OpcionRespuesta.class);
        verify(opcionRespuestaDAO).crear(captor.capture());

        OpcionRespuesta persistida = captor.getValue();
        assertTrue(persistida.getActivo());
        assertEquals("ESCALA 3 NIVELES", persistida.getNombre());
        assertEquals("BAJO, MEDIO Y ALTO", persistida.getDescripcion());
        assertEquals(3, persistida.getItems().size());
        assertEquals(1, persistida.getItems().get(0).getOrdenVisualizacion());
        assertEquals("BAJO", persistida.getItems().get(0).getDescripcion());
        assertEquals(2, persistida.getItems().get(1).getOrdenVisualizacion());
        assertEquals("MEDIO", persistida.getItems().get(1).getDescripcion());
        assertEquals(3, persistida.getItems().get(2).getOrdenVisualizacion());
        assertEquals("ALTO", persistida.getItems().get(2).getDescripcion());
        assertSame(persistida, persistida.getItems().get(0).getOpcionRespuesta());
    }
}
