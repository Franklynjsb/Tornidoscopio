package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dominio.Factor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FactorDAOImpl implements IFactorDAO {

    @PersistenceContext
    private EntityManager em;

    // CU017 - Persiste un nuevo factor asociado a su competencia
    @Override
    public void crear(Factor f) {
        if (f.getCompetencia() != null
                && !em.contains(f.getCompetencia())
                && f.getCompetencia().getId() != null) {
            f.setCompetencia(em.getReference(Competencia.class, f.getCompetencia().getId()));
        }
        em.persist(f);
    }

    @Override
    public void modificar(Factor f) {
        em.merge(f);
    }

    // Baja lógica: marca el factor como inactivo (activo = false)
    @Override
    public void eliminar(Long id) {
        if (id == null) {
            return;
        }
        Factor f = em.find(Factor.class, id);
        if (f != null) {
            f.setActivo(false);
            em.merge(f);
        }
    }

    // CU017 - Búsqueda de factores activos; si el criterio es vacío devuelve todos los factores activos.
    @Override
    public List<Factor> buscar(String criterio) {
        if (criterio == null || criterio.isBlank()) {
            return em.createQuery(
                            "SELECT f FROM Factor f JOIN FETCH f.competencia c " +
                            "WHERE f.activo = true " +
                            "ORDER BY c.nombre ASC, f.nroOrden ASC",
                            Factor.class)
                    .getResultList();
        }
        return em.createQuery(
                        "SELECT f FROM Factor f JOIN FETCH f.competencia c " +
                        "WHERE f.activo = true " +
                        "AND (LOWER(f.nombre) LIKE LOWER(:criterio) OR LOWER(c.nombre) LIKE LOWER(:criterio)) " +
                        "ORDER BY c.nombre ASC, f.nroOrden ASC",
                        Factor.class)
                .setParameter("criterio", "%" + criterio.trim() + "%")
                .getResultList();
    }

    // CU021 y CU017 - Factores activos de una competencia ordenados por nroOrden.
    // Se trae la Competencia junto al Factor para poder armar el FactorDTO (idCompetencia, nombreCompetencia).
    @Override
    public List<Factor> buscarPorCompetencia(Long idCompetencia) {
        return em.createQuery(
                        "SELECT f FROM Factor f JOIN FETCH f.competencia c " +
                        "WHERE c.id = :idCompetencia AND f.activo = true " +
                        "ORDER BY f.nroOrden ASC",
                        Factor.class)
                .setParameter("idCompetencia", idCompetencia)
                .getResultList();
    }

    // CU021 - 1.A.1 Generar con IA y Paso 3 (mapeo de la Pregunta)
    @Override
    public Factor buscarPorId(Long id) {
        if (id == null) {
            return null;
        }
        return em.find(Factor.class, id);
    }
}
