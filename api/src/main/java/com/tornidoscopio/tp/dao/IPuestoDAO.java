package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Puesto;

import java.util.List;

public interface IPuestoDAO {
    void crear(Puesto p);
    void modificar(Puesto p);
    void eliminar(Long id);
    List<Puesto> buscar(String criterio);
    Puesto buscarPorId(Long id);
    /** CU009 - Flujo 2.B: indica si ya existe un puesto, activo o no, con ese código. */
    boolean existePorCodigo(String codigo);
    /** CU009 - Flujo 2.B: indica si ya existe un puesto, activo o no, con ese nombre. */
    boolean existePorNombre(String nombre);
}
