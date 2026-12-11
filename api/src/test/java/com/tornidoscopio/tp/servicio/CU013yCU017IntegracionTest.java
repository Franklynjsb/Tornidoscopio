package com.tornidoscopio.tp.servicio;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tornidoscopio.tp.dao.ICompetenciaDAO;
import com.tornidoscopio.tp.dao.IFactorDAO;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dominio.Factor;
import com.tornidoscopio.tp.dto.CompetenciaDTO;
import com.tornidoscopio.tp.dto.FactorDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de integración end-to-end de los CU013 (Dar de alta Competencia) y CU017 (Dar de alta Factor)
 * contra PostgreSQL (tanto a nivel servicio/DAO como vía endpoints REST con MockMvc).
 * Solo se ejecuta cuando está definida la variable de entorno {@code DB_URL}.
 * Al estar anotada con {@link Transactional}, Spring realiza rollback automático al finalizar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class CU013yCU017IntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GestorCompetencias gestorCompetencias;

    @Autowired
    private GestorFactores gestorFactores;

    @Autowired
    private ICompetenciaDAO competenciaDAO;

    @Autowired
    private IFactorDAO factorDAO;

    @PersistenceContext
    private EntityManager em;

    @Test
    @DisplayName("CU013 y CU017 Integración BD - Alta de competencia y factor, validación de duplicados y baja lógica en DAO")
    void flujoCompletoCU013yCU017_contraBaseDeDatosReal() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String codigoUnico = "CMP-T-" + sufijo;
        String nombreCompUnico = "COMPETENCIA TEST " + sufijo;

        // 1. CU013: Dar de alta una competencia nueva
        CompetenciaDTO compDTO = CompetenciaDTO.builder()
                .codigo(codigoUnico.toLowerCase())
                .nombre(nombreCompUnico.toLowerCase())
                .descripcion("descripción de prueba integración")
                .build();

        gestorCompetencias.alta(compDTO);
        em.flush();
        em.clear();

        assertNotNull(compDTO.getId(), "La competencia creada debe tener ID asignado");
        assertEquals(codigoUnico, compDTO.getCodigo());
        assertEquals(nombreCompUnico, compDTO.getNombre());

        // 2. CU013 Flujo 2.B: Intentar crear competencia con código o nombre repetido
        ReglaNegocioException exCompDup = assertThrows(
                ReglaNegocioException.class,
                () -> gestorCompetencias.alta(CompetenciaDTO.builder()
                        .codigo(codigoUnico)
                        .nombre("OTRO NOMBRE " + sufijo)
                        .descripcion("DESC")
                        .build())
        );
        assertEquals("COMPETENCIA_DUPLICADA", exCompDup.getCodigo());

        // 3. CU017: Dar de alta un factor asociado a la competencia creada
        String nombreFactorUnico = "FACTOR TEST " + sufijo;
        FactorDTO factorDTO = FactorDTO.builder()
                .nombre(nombreFactorUnico.toLowerCase())
                .descripcion("descripción del factor de prueba")
                .idCompetencia(compDTO.getId())
                .nroOrden(1)
                .build();

        gestorFactores.alta(factorDTO);
        em.flush();
        em.clear();

        assertNotNull(factorDTO.getId(), "El factor creado debe tener ID asignado");
        assertEquals(nombreFactorUnico, factorDTO.getNombre());
        assertEquals(nombreCompUnico, factorDTO.getNombreCompetencia());

        // 4. CU017 Flujo 2.B: Nombre de factor duplicado
        ReglaNegocioException exFactorDup = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(FactorDTO.builder()
                        .nombre(nombreFactorUnico)
                        .descripcion("OTRA DESC")
                        .idCompetencia(compDTO.getId())
                        .nroOrden(2)
                        .build())
        );
        assertEquals("FACTOR_DUPLICADO", exFactorDup.getCodigo());

        // 5. CU017 Flujo 2.C: Nro de orden repetido para la misma competencia
        ReglaNegocioException exOrdenDup = assertThrows(
                ReglaNegocioException.class,
                () -> gestorFactores.alta(FactorDTO.builder()
                        .nombre("OTRO FACTOR " + sufijo)
                        .descripcion("OTRA DESC")
                        .idCompetencia(compDTO.getId())
                        .nroOrden(1)
                        .build())
        );
        assertEquals("ORDEN_DUPLICADO", exOrdenDup.getCodigo());

        // 6. Verificar buscar en FactorDAOImpl y GestorFactores
        List<FactorDTO> encontrados = gestorFactores.buscar(nombreFactorUnico);
        assertEquals(1, encontrados.size());
        assertEquals(factorDTO.getId(), encontrados.get(0).getId());

        // 7. Verificar modificar y eliminar (baja lógica activo = false) en ambos DAOs
        Factor factorBD = factorDAO.buscarPorId(factorDTO.getId());
        factorBD.setDescripcion("DESCRIPCIÓN MODIFICADA");
        factorDAO.modificar(factorBD);
        factorDAO.eliminar(factorDTO.getId());
        em.flush();
        em.clear();

        Factor factorEliminado = factorDAO.buscarPorId(factorDTO.getId());
        assertFalse(factorEliminado.getActivo(), "La baja lógica debe marcar factor.activo = false");

        Competencia compBD = competenciaDAO.buscarPorId(compDTO.getId());
        compBD.setDescripcion("DESCRIPCIÓN MODIFICADA");
        competenciaDAO.modificar(compBD);
        competenciaDAO.eliminar(compDTO.getId());
        em.flush();
        em.clear();

        Competencia compEliminada = competenciaDAO.buscarPorId(compDTO.getId());
        assertFalse(compEliminada.getActivo(), "La baja lógica debe marcar competencia.activo = false");
    }

    @Test
    @DisplayName("CU013 y CU017 Integración HTTP - POST y GET /api/competencias y /api/factores contra BD real")
    void endpointsRestCU013yCU017_contraBaseDeDatosReal() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String codigo = "CMP-HTTP-" + sufijo;
        String nombreComp = "COMP HTTP " + sufijo;

        // 1. POST /api/competencias con datos vacíos -> 400 OMISIONES
        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("OMISIONES"));

        // 2. POST /api/competencias válido -> 201 Created
        CompetenciaDTO compReq = CompetenciaDTO.builder()
                .codigo(codigo.toLowerCase())
                .nombre(nombreComp.toLowerCase())
                .descripcion("desc competencia http")
                .build();

        MvcResult compRes = mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(compReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.nombre").value(nombreComp))
                .andReturn();

        CompetenciaDTO compCreada = objectMapper.readValue(
                compRes.getResponse().getContentAsString(), CompetenciaDTO.class);
        assertNotNull(compCreada.getId());

        // 3. POST /api/competencias duplicada -> 409 Conflict
        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(compReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("COMPETENCIA_DUPLICADA"));

        // 4. POST /api/factores válido -> 201 Created
        String nombreFactor = "FACTOR HTTP " + sufijo;
        FactorDTO factorReq = FactorDTO.builder()
                .nombre(nombreFactor.toLowerCase())
                .descripcion("desc factor http")
                .idCompetencia(compCreada.getId())
                .nroOrden(1)
                .build();

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(factorReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombreFactor))
                .andExpect(jsonPath("$.nombreCompetencia").value(nombreComp));

        // 5. POST /api/factores con mismo orden -> 409 ORDEN_DUPLICADO
        FactorDTO factorMismoOrden = FactorDTO.builder()
                .nombre("OTRO FACTOR HTTP " + sufijo)
                .descripcion("otra desc")
                .idCompetencia(compCreada.getId())
                .nroOrden(1)
                .build();

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(factorMismoOrden)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ORDEN_DUPLICADO"));

        // 6. GET /api/factores y GET /api/competencias/{id}/factores devuelven el factor creado
        mockMvc.perform(get("/api/factores").param("criterios", nombreFactor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value(nombreFactor));

        mockMvc.perform(get("/api/competencias/" + compCreada.getId() + "/factores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value(nombreFactor));
    }
}
