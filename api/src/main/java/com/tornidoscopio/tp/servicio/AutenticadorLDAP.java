package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.IAdministradorDAO;
import com.tornidoscopio.tp.dominio.Administrador;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AutenticadorLDAP implements IServicioAutenticacion {

    private static final int MAX_LONGITUD_USUARIO = 15;
    private static final int MAX_LONGITUD_CONTRASENA = 20;

    private final IAdministradorDAO administradorDAO;

    @Autowired
    public AutenticadorLDAP(IAdministradorDAO administradorDAO) {
        this.administradorDAO = administradorDAO;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean validarUsuario(String u, String p) {
        if (u == null || p == null || u.isBlank() || p.isEmpty()) {
            return false;
        }
        if (u.length() > MAX_LONGITUD_USUARIO || p.length() > MAX_LONGITUD_CONTRASENA) {
            return false;
        }
        Administrador admin = administradorDAO.buscarPorUsuario(u.trim());
        return admin != null
                && Boolean.TRUE.equals(admin.getActivo())
                && p.equals(admin.getContrasena());
    }
}
