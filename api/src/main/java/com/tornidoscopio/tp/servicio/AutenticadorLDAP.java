package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.IConsultorDAO;
import com.tornidoscopio.tp.dominio.Consultor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AutenticadorLDAP implements IServicioAutenticacion {

    private static final int MAX_LONGITUD_USUARIO = 15;
    private static final int MAX_LONGITUD_CONTRASENA = 20;

    private final IConsultorDAO consultorDAO;

    @Autowired
    public AutenticadorLDAP(IConsultorDAO consultorDAO) {
        this.consultorDAO = consultorDAO;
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
        Consultor consultor = consultorDAO.buscarPorUsuario(u.trim());
        return consultor != null
                && Boolean.TRUE.equals(consultor.getActivo())
                && p.equals(consultor.getContrasena());
    }
}
