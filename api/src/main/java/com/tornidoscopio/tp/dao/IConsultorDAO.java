package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Consultor;

public interface IConsultorDAO {
    Consultor buscarPorUsuario(String usuario);
}
