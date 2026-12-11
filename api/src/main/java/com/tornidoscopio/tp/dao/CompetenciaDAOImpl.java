package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Competencia;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CompetenciaDAOImpl implements ICompetenciaDAO {

    @PersistenceContext
    private EntityManager em;

    // CU013 - Persiste una nueva competencia
    @Override
    public void crear(Competencia c) {
        em.persist(c);
    }

    @Override
    public void modificar(Competencia c) {
        em.merge(c);
    }

    // Baja lógica: marca la competencia como inactiva (activo = false)
    @Override
    public void eliminar(Long id) {
        if (id == null) {
            return;
        }
        Competencia c = em.find(Competencia.class, id);
        if (c != null) {
            c.setActivo(false);
            em.merge(c);
        }
    }

    // CU021 y CU013 - Carga de Competencias activas.
    // Si el criterio es vacío devuelve todas las competencias activas; si no, filtra por código o nombre.
    @Override
    public List<Competencia> buscar(String criterio) {
        if (criterio == null || criterio.isBlank()) {
            return em.createQuery(
                            "SELECT c FROM Competencia c WHERE c.activo = true ORDER BY c.nombre ASC",
                            Competencia.class)
                    .getResultList();
        }
        return em.createQuery(
                        "SELECT c FROM Competencia c " +
                        "WHERE c.activo = true " +
                        "AND (LOWER(c.codigo) LIKE LOWER(:criterio) OR LOWER(c.nombre) LIKE LOWER(:criterio)) " +
                        "ORDER BY c.nombre ASC",
                        Competencia.class)
                .setParameter("criterio", "%" + criterio.trim() + "%")
                .getResultList();
    }

    // CU021 y CU017 - Busca una competencia por ID
    @Override
    public Competencia buscarPorId(Long id) {
        if (id == null) {
            return null;
        }
        return em.find(Competencia.class, id);
    }
}
