package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.IAdministradorDAO;
import com.tornidoscopio.tp.dominio.Administrador;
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
    private IAdministradorDAO administradorDAO;

    @InjectMocks
    private AutenticadorLDAP autenticador;

    @Test
    @DisplayName("CU01 - Administrador activo con contraseña correcta retorna true")
    void validarUsuario_valido() {
        Administrador admin = Administrador.builder()
                .id(1L)
                .usuario("ADMIN")
                .contrasena("admin123")
                .activo(true)
                .build();
        when(administradorDAO.buscarPorUsuario("ADMIN")).thenReturn(admin);

        assertTrue(autenticador.validarUsuario("ADMIN", "admin123"));
        verify(administradorDAO).buscarPorUsuario("ADMIN");
    }

    @Test
    @DisplayName("CU01 - Contraseña incorrecta, inactivo, inexistente o nulos retornan false")
    void validarUsuario_invalido() {
        Administrador admin = Administrador.builder()
                .id(1L)
                .usuario("ADMIN")
                .contrasena("admin123")
                .activo(true)
                .build();
        when(administradorDAO.buscarPorUsuario("ADMIN")).thenReturn(admin);
        when(administradorDAO.buscarPorUsuario("INEXISTENTE")).thenReturn(null);

        assertFalse(autenticador.validarUsuario("ADMIN", "incorrecta"));
        assertFalse(autenticador.validarUsuario("INEXISTENTE", "admin123"));
        assertFalse(autenticador.validarUsuario(null, "admin123"));
        assertFalse(autenticador.validarUsuario("ADMIN", null));
        assertFalse(autenticador.validarUsuario("", "admin123"));
        assertFalse(autenticador.validarUsuario("ADMIN", ""));

        admin.setActivo(false);
        assertFalse(autenticador.validarUsuario("ADMIN", "admin123"));
    }

    @Test
    @DisplayName("CU01 - Longitudes mayores a los máximos LDAP (usuario > 15, contraseña > 20) no consultan DAO y retornan false")
    void validarUsuario_excedeLongitudesMaximas() {
        assertFalse(autenticador.validarUsuario("USUARIO123456789", "admin123"));
        assertFalse(autenticador.validarUsuario("ADMIN", "123456789012345678901"));
        verifyNoInteractions(administradorDAO);
    }
}
