package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Administrador;

public interface IAdministradorDAO {
    Administrador buscarPorUsuario(String usuario);
}
