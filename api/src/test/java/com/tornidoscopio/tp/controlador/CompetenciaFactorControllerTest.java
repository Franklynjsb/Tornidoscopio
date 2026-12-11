package com.tornidoscopio.tp.controlador;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tornidoscopio.tp.dto.CompetenciaDTO;
import com.tornidoscopio.tp.dto.FactorDTO;
import com.tornidoscopio.tp.excepciones.EntidadNoEncontradaException;
import com.tornidoscopio.tp.excepciones.GlobalExceptionHandler;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import com.tornidoscopio.tp.servicio.GestorCompetencias;
import com.tornidoscopio.tp.servicio.GestorFactores;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CompetenciaFactorControllerTest {

    @Mock
    private GestorCompetencias gestorCompetencias;

    @Mock
    private GestorFactores gestorFactores;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        CompetenciaFactorController controller =
                new CompetenciaFactorController(gestorCompetencias, gestorFactores);
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("POST /api/competencias devuelve 201 Created con la competencia creada")
    void altaCompetencia_valida_retorna201() throws Exception {
        doAnswer(invocation -> {
            CompetenciaDTO dto = invocation.getArgument(0);
            dto.setId(10L);
            dto.setCodigo("CMP-010");
            dto.setNombre("INNOVACIÓN");
            dto.setDescripcion("CAPACIDAD CREATIVA.");
            return null;
        }).when(gestorCompetencias).alta(any(CompetenciaDTO.class));

        CompetenciaDTO request = CompetenciaDTO.builder()
                .codigo("cmp-010")
                .nombre("innovación")
                .descripcion("capacidad creativa.")
                .build();

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.codigo").value("CMP-010"))
                .andExpect(jsonPath("$.nombre").value("INNOVACIÓN"));
    }

    @Test
    @DisplayName("POST /api/competencias devuelve 400 Bad Request ante omisiones y 409 Conflict ante duplicados")
    void altaCompetencia_erroresValidacion() throws Exception {
        doThrow(new ReglaNegocioException("OMISIONES", "Faltan datos obligatorios",
                List.of("Debe ingresar el código de la competencia")))
                .when(gestorCompetencias).alta(any(CompetenciaDTO.class));

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("OMISIONES"))
                .andExpect(jsonPath("$.detalles[0]").value("Debe ingresar el código de la competencia"));

        doThrow(new ReglaNegocioException("COMPETENCIA_DUPLICADA", "Ya existe una competencia", null))
                .when(gestorCompetencias).alta(any(CompetenciaDTO.class));

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"CMP-001\",\"nombre\":\"X\",\"descripcion\":\"Y\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("COMPETENCIA_DUPLICADA"));
    }

    @Test
    @DisplayName("POST /api/factores devuelve 201 Created con el factor creado")
    void altaFactor_valido_retorna201() throws Exception {
        doAnswer(invocation -> {
            FactorDTO dto = invocation.getArgument(0);
            dto.setId(20L);
            dto.setNombre("MENTORÍA");
            dto.setDescripcion("ACOMPAÑAMIENTO.");
            dto.setNombreCompetencia("LIDERAZGO");
            return null;
        }).when(gestorFactores).alta(any(FactorDTO.class));

        FactorDTO request = FactorDTO.builder()
                .nombre("mentoría")
                .descripcion("acompañamiento.")
                .idCompetencia(2L)
                .nroOrden(3)
                .build();

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.nombre").value("MENTORÍA"))
                .andExpect(jsonPath("$.nombreCompetencia").value("LIDERAZGO"));
    }

    @Test
    @DisplayName("POST /api/factores devuelve 404 cuando competencia no existe y 409 cuando orden está repetido")
    void altaFactor_erroresValidacion() throws Exception {
        doThrow(new EntidadNoEncontradaException("No se encontró una competencia activa con el ID 99"))
                .when(gestorFactores).alta(any(FactorDTO.class));

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"descripcion\":\"Y\",\"idCompetencia\":99,\"nroOrden\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));

        doThrow(new ReglaNegocioException("ORDEN_DUPLICADO", "Orden repetido", null))
                .when(gestorFactores).alta(any(FactorDTO.class));

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"descripcion\":\"Y\",\"idCompetencia\":1,\"nroOrden\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ORDEN_DUPLICADO"));
    }

    @Test
    @DisplayName("GET /api/factores devuelve lista de factores activos")
    void buscarFactores_retornaLista() throws Exception {
        when(gestorFactores.buscar("SINERGIA")).thenReturn(List.of(
                new FactorDTO(2L, "SINERGIA DE EQUIPO", "DESC", 2, 1L, "TRABAJO EN EQUIPO")
        ));

        mockMvc.perform(get("/api/factores").param("criterios", "SINERGIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].nombre").value("SINERGIA DE EQUIPO"));
    }
}
