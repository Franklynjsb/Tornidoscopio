package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Consultor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

/**
 * Implementación JPA del patrón DAO para la entidad {@link Consultor}.
 */
@Repository
public class ConsultorDAOImpl implements IConsultorDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Consultor buscarPorUsuario(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            return null;
        }
        return em.createQuery(
                        "SELECT c FROM Consultor c " +
                        "WHERE c.activo = true " +
                        "AND UPPER(c.usuario) = :usuario",
                        Consultor.class)
                .setParameter("usuario", usuario.trim().toUpperCase())
                .getResultStream()
                .findFirst()
                .orElse(null);
    }
}
