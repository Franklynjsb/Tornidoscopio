package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICandidatoDAO;
import com.tornidoscopio.tp.dao.ICuestionarioDAO;
import com.tornidoscopio.tp.dominio.Candidato;
import com.tornidoscopio.tp.dominio.Cuestionario;
import com.tornidoscopio.tp.dominio.EstadoCuestionario;
import com.tornidoscopio.tp.dominio.TipoDocumento;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GestorAutenticacionTest {

    @Mock
    private IServicioAutenticacion servicioAutenticacion;

    @Mock
    private ICandidatoDAO candidatoDAO;

    @Mock
    private ICuestionarioDAO cuestionarioDAO;

    @InjectMocks
    private GestorAutenticacion gestorAutenticacion;

    private Candidato candidatoActivo;

    @BeforeEach
    void setUp() {
        candidatoActivo = Candidato.builder()
                .nroCandidato(1001L)
                .tipoDocumento(TipoDocumento.DNI)
                .nroDocumento("40123456")
                .eliminado(false)
                .build();
    }

    @Test
    @DisplayName("CU01 - loginConsultor válido retorna true")
    void loginConsultor_valido() {
        when(servicioAutenticacion.validarUsuario("CONSULTOR", "consultor123")).thenReturn(true);

        assertTrue(gestorAutenticacion.loginConsultor("CONSULTOR", "consultor123"));
        verify(servicioAutenticacion).validarUsuario("CONSULTOR", "consultor123");
    }

    @Test
    @DisplayName("CU01 Paso 5.A.1 - loginConsultor inválido lanza excepción con mensaje exacto")
    void loginConsultor_invalido_lanzaExcepcion() {
        when(servicioAutenticacion.validarUsuario("CONSULTOR", "mal")).thenReturn(false);

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestorAutenticacion.loginConsultor("CONSULTOR", "mal")
        );
        assertEquals("El usuario o la contraseña no son válidos", ex.getMessage());
    }

    @Test
    @DisplayName("CU01 - loginCandidato con cuestionario ACTIVO o EN_PROCESO y candidato coincidente retorna true")
    void loginCandidato_valido() {
        Cuestionario activo = Cuestionario.builder()
                .id(1L)
                .claveIngreso("CLAVE123")
                .estado(EstadoCuestionario.ACTIVO)
                .candidato(candidatoActivo)
                .build();
        when(cuestionarioDAO.buscarPorClaveIngreso("CLAVE123")).thenReturn(activo);

        assertTrue(gestorAutenticacion.loginCandidato(TipoDocumento.DNI, "40123456", "CLAVE123"));

        Cuestionario enProceso = Cuestionario.builder()
                .id(2L)
                .claveIngreso("CLAVE456")
                .estado(EstadoCuestionario.EN_PROCESO)
                .candidato(candidatoActivo)
                .build();
        when(cuestionarioDAO.buscarPorClaveIngreso("CLAVE456")).thenReturn(enProceso);

        assertTrue(gestorAutenticacion.loginCandidato(TipoDocumento.DNI, "40123456", "CLAVE456"));
    }

    @Test
    @DisplayName("CU01 Paso 3.A.2.2 - loginCandidato con clave inexistente, candidato eliminado, documento erróneo o estado inválido")
    void loginCandidato_invalido_lanzaExcepcion() {
        when(cuestionarioDAO.buscarPorClaveIngreso("NOEXISTE")).thenReturn(null);
        ReglaNegocioException ex1 = assertThrows(ReglaNegocioException.class,
                () -> gestorAutenticacion.loginCandidato(TipoDocumento.DNI, "40123456", "NOEXISTE"));
        assertEquals("Los datos ingresados no son válidos o no existe un cuestionario para el Candidato", ex1.getMessage());

        Cuestionario cuestionario = Cuestionario.builder()
                .id(1L)
                .claveIngreso("CLAVE123")
                .estado(EstadoCuestionario.ACTIVO)
                .candidato(candidatoActivo)
                .build();
        when(cuestionarioDAO.buscarPorClaveIngreso("CLAVE123")).thenReturn(cuestionario);

        assertThrows(ReglaNegocioException.class,
                () -> gestorAutenticacion.loginCandidato(TipoDocumento.LE, "40123456", "CLAVE123"));
        assertThrows(ReglaNegocioException.class,
                () -> gestorAutenticacion.loginCandidato(TipoDocumento.DNI, "99999999", "CLAVE123"));

        candidatoActivo.setEliminado(true);
        assertThrows(ReglaNegocioException.class,
                () -> gestorAutenticacion.loginCandidato(TipoDocumento.DNI, "40123456", "CLAVE123"));

        candidatoActivo.setEliminado(false);
        cuestionario.setEstado(EstadoCuestionario.COMPLETO);
        ReglaNegocioException ex2 = assertThrows(ReglaNegocioException.class,
                () -> gestorAutenticacion.loginCandidato(TipoDocumento.DNI, "40123456", "CLAVE123"));
        assertEquals("Los datos ingresados no son válidos o no existe un cuestionario para el Candidato", ex2.getMessage());
    }
}
