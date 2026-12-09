package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.ItemOpcion;
import com.tornidoscopio.tp.dominio.OpcionRespuesta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ItemOpcionDAOImpl implements IItemOpcionDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void crear(ItemOpcion i) {
        if (i.getOpcionRespuesta() != null
                && !em.contains(i.getOpcionRespuesta())
                && i.getOpcionRespuesta().getId() != null) {
            i.setOpcionRespuesta(em.getReference(OpcionRespuesta.class, i.getOpcionRespuesta().getId()));
        }
        em.persist(i);
    }

    @Override
    public void modificar(ItemOpcion i) {
        em.merge(i);
    }

    @Override
    public void eliminar(Long id) {
        ItemOpcion i = em.find(ItemOpcion.class, id);
        if (i != null) {
            em.remove(i);
        }
    }

    // CU021 y CU024 - Ítems de la OpcionRespuesta ordenados por ordenVisualizacion
    @Override
    public List<ItemOpcion> buscarPorOpcion(Long idOpcion) {
        return em.createQuery(
                        "SELECT i FROM ItemOpcion i " +
                        "WHERE i.opcionRespuesta.id = :idOpcion " +
                        "ORDER BY i.ordenVisualizacion ASC",
                        ItemOpcion.class)
                .setParameter("idOpcion", idOpcion)
                .getResultList();
    }
}
