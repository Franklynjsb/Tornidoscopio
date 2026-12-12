package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.IConsultorDAO;
import com.tornidoscopio.tp.dominio.Consultor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutenticadorLDAPTest {

    @Mock
    private IConsultorDAO consultorDAO;

    @InjectMocks
    private AutenticadorLDAP autenticador;

    @Test
    @DisplayName("CU01 - Consultor activo con contraseña correcta retorna true")
    void validarUsuario_valido() {
        Consultor consultor = Consultor.builder()
                .id(1L)
                .usuario("CONSULTOR")
                .contrasena("consultor123")
                .activo(true)
                .build();
        when(consultorDAO.buscarPorUsuario("CONSULTOR")).thenReturn(consultor);

        assertTrue(autenticador.validarUsuario("CONSULTOR", "consultor123"));
        verify(consultorDAO).buscarPorUsuario("CONSULTOR");
    }

    @Test
    @DisplayName("CU01 - Contraseña incorrecta, inactivo, inexistente o nulos retornan false")
    void validarUsuario_invalido() {
        Consultor consultor = Consultor.builder()
                .id(1L)
                .usuario("CONSULTOR")
                .contrasena("consultor123")
                .activo(true)
                .build();
        when(consultorDAO.buscarPorUsuario("CONSULTOR")).thenReturn(consultor);
        when(consultorDAO.buscarPorUsuario("INEXISTENTE")).thenReturn(null);

        assertFalse(autenticador.validarUsuario("CONSULTOR", "incorrecta"));
        assertFalse(autenticador.validarUsuario("INEXISTENTE", "consultor123"));
        assertFalse(autenticador.validarUsuario(null, "consultor123"));
        assertFalse(autenticador.validarUsuario("CONSULTOR", null));
        assertFalse(autenticador.validarUsuario("", "consultor123"));
        assertFalse(autenticador.validarUsuario("CONSULTOR", ""));

        consultor.setActivo(false);
        assertFalse(autenticador.validarUsuario("CONSULTOR", "consultor123"));
    }

    @Test
    @DisplayName("CU01 - Longitudes mayores a los máximos LDAP (usuario > 15, contraseña > 20) no consultan DAO y retornan false")
    void validarUsuario_excedeLongitudesMaximas() {
        assertFalse(autenticador.validarUsuario("USUARIO123456789", "consultor123"));
        assertFalse(autenticador.validarUsuario("CONSULTOR", "123456789012345678901"));
        verifyNoInteractions(consultorDAO);
    }
}
