package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.Administrador;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

/**
 * Implementación JPA del patrón DAO para la entidad {@link Administrador}.
 */
@Repository
public class AdministradorDAOImpl implements IAdministradorDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Administrador buscarPorUsuario(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            return null;
        }
        return em.createQuery(
                        "SELECT a FROM Administrador a " +
                        "WHERE a.activo = true " +
                        "AND UPPER(a.usuario) = :usuario",
                        Administrador.class)
                .setParameter("usuario", usuario.trim().toUpperCase())
                .getResultStream()
                .findFirst()
                .orElse(null);
    }
}
