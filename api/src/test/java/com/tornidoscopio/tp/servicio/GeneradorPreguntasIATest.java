package com.tornidoscopio.tp.servicio;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dominio.Factor;
import com.tornidoscopio.tp.dominio.ItemOpcion;
import com.tornidoscopio.tp.dominio.OpcionRespuesta;
import com.tornidoscopio.tp.dto.PreguntaSugeridaDTO;
import com.tornidoscopio.tp.excepciones.ServicioIAException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeneradorPreguntasIATest {

    private static final String TEST_URL = "https://generativelanguage.googleapis.com/v1/interactions";
    private static final String PRIMARY_MODEL = "gemini-3.5-flash-lite";
    private static final String FALLBACK_MODEL = "gemini-3.1-flash-lite";

    private ObjectMapper objectMapper;
    private Competencia competencia;
    private Factor factor;
    private OpcionRespuesta opcionRespuesta;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        competencia = Competencia.builder()
                .id(1L)
                .codigo("COMP-01")
                .nombre("GESTIÓN DE PROYECTOS")
                .descripcion("Planificación y control de proyectos de software")
                .activo(true)
                .build();

        factor = Factor.builder()
                .id(2L)
                .nombre("GESTIÓN DEL ALCANCE")
                .descripcion("Control de requerimientos y WBS")
                .nroOrden(1)
                .activo(true)
                .competencia(competencia)
                .build();

        opcionRespuesta = OpcionRespuesta.builder()
                .id(3L)
                .nombre("VERDADERO / FALSO")
                .descripcion("Opción dicotómica")
                .activo(true)
                .items(List.of(
                        ItemOpcion.builder().id(10L).ordenVisualizacion(1).descripcion("VERDADERO").build(),
                        ItemOpcion.builder().id(11L).ordenVisualizacion(2).descripcion("FALSO").build()
                ))
                .build();
    }

    @Test
    @DisplayName("CU033 Flujo 4.A - sin API key lanza ServicioIAException con el mensaje del enunciado")
    void generarPregunta_sinApiKey_lanzaServicioIAException() {
        GeneradorPreguntasIA generador = new GeneradorPreguntasIA(
                RestClient.builder().build(), objectMapper, "", List.of(PRIMARY_MODEL), TEST_URL
        );

        ServicioIAException ex = assertThrows(
                ServicioIAException.class,
                () -> generador.generarPregunta(competencia, factor, "WBS", opcionRespuesta)
        );

        assertEquals(ServicioIAException.MENSAJE_DEFAULT, ex.getMessage());
    }

    @Test
    @DisplayName("CU033 Paso 3 y 4 - invoca Gemini Interactions API y devuelve PreguntaSugeridaDTO en mayúsculas")
    void generarPregunta_respuestaValida_retornaSugeridaNormalizada() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        GeneradorPreguntasIA generador = new GeneradorPreguntasIA(
                builder.build(), objectMapper, "test-api-key", List.of(PRIMARY_MODEL), TEST_URL
        );

        String responseJson = """
                {
                  "id": "v1_test_123",
                  "status": "completed",
                  "steps": [
                    {
                      "type": "model_output",
                      "content": [
                        {
                          "type": "text",
                          "text": "{\\"nombrePregunta\\": \\"definición de wbs\\", \\"enunciado\\": \\"¿la estructura de desglose de trabajo define el alcance total?\\", \\"descripcion\\": \\"evalúa conocimiento sobre alcance\\"}"
                        }
                      ]
                    }
                  ]
                }
                """;

        mockServer.expect(requestTo(TEST_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-api-key"))
                .andExpect(jsonPath("$.model").value(PRIMARY_MODEL))
                .andExpect(jsonPath("$.store").value(false))
                .andExpect(jsonPath("$.response_format.mime_type").value("application/json"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        PreguntaSugeridaDTO resultado = generador.generarPregunta(competencia, factor, "WBS", opcionRespuesta);

        mockServer.verify();
        assertNotNull(resultado);
        assertEquals("DEFINICIÓN DE WBS", resultado.getNombrePregunta());
        assertEquals("¿LA ESTRUCTURA DE DESGLOSE DE TRABAJO DEFINE EL ALCANCE TOTAL?", resultado.getEnunciado());
        assertEquals("EVALÚA CONOCIMIENTO SOBRE ALCANCE", resultado.getDescripcion());
    }

    @Test
    @DisplayName("CU033 - si el modelo principal responde 503 hace fallback automático al siguiente modelo")
    void generarPregunta_fallbackCuandoPrincipalFalla_retornaSugerida() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        GeneradorPreguntasIA generador = new GeneradorPreguntasIA(
                builder.build(), objectMapper, "test-api-key", List.of(PRIMARY_MODEL, FALLBACK_MODEL), TEST_URL
        );

        String responseJson = """
                {
                  "id": "v1_test_fallback",
                  "status": "completed",
                  "steps": [
                    {
                      "type": "model_output",
                      "content": [
                        {
                          "type": "text",
                          "text": "{\\"nombrePregunta\\": \\"control de alcance\\", \\"enunciado\\": \\"¿todo cambio de alcance requiere aprobación?\\", \\"descripcion\\": \\"evalúa control de cambios\\"}"
                        }
                      ]
                    }
                  ]
                }
                """;

        mockServer.expect(requestTo(TEST_URL))
                .andExpect(jsonPath("$.model").value(PRIMARY_MODEL))
                .andRespond(withServiceUnavailable());

        mockServer.expect(requestTo(TEST_URL))
                .andExpect(jsonPath("$.model").value(FALLBACK_MODEL))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        PreguntaSugeridaDTO resultado = generador.generarPregunta(competencia, factor, null, opcionRespuesta);

        mockServer.verify();
        assertEquals("CONTROL DE ALCANCE", resultado.getNombrePregunta());
    }

    @Test
    @DisplayName("CU033 Flujo 4.A - si todos los modelos fallan se lanza ServicioIAException")
    void generarPregunta_errorHttpEnTodosLosModelos_lanzaServicioIAException() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        GeneradorPreguntasIA generador = new GeneradorPreguntasIA(
                builder.build(), objectMapper, "test-api-key", List.of(PRIMARY_MODEL), TEST_URL
        );

        mockServer.expect(requestTo(TEST_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServiceUnavailable());

        ServicioIAException ex = assertThrows(
                ServicioIAException.class,
                () -> generador.generarPregunta(competencia, factor, null, opcionRespuesta)
        );

        mockServer.verify();
        assertEquals(ServicioIAException.MENSAJE_DEFAULT, ex.getMessage());
    }
}
