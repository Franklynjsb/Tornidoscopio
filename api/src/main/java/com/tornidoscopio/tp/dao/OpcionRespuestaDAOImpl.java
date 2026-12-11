package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.OpcionRespuesta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OpcionRespuestaDAOImpl implements IOpcionRespuestaDAO {

    @PersistenceContext
    private EntityManager em;

    // CU029 - Paso 3: persiste la nueva Opción de Respuesta junto con sus ItemOpcion (cascade = ALL)
    @Override
    public void crear(OpcionRespuesta o) {
        em.persist(o);
    }

    @Override
    public void modificar(OpcionRespuesta o) {
        em.merge(o);
    }

    @Override
    public void eliminar(Long id) {
        OpcionRespuesta o = em.find(OpcionRespuesta.class, id);
        if (o != null) {
            o.setActivo(false);
            em.merge(o);
        }
    }

    // CU024 (Paso 3 y 4) y CU021 - Carga de Opciones de Respuesta.
    // Si el criterio es vacío devuelve todas las opciones activas; si no, filtra por "contiene" en nombre.
    @Override
    public List<OpcionRespuesta> buscar(String criterio) {
        if (criterio == null || criterio.isBlank()) {
            return em.createQuery(
                            "SELECT o FROM OpcionRespuesta o WHERE o.activo = true ORDER BY o.nombre ASC",
                            OpcionRespuesta.class)
                    .getResultList();
        }
        return em.createQuery(
                        "SELECT o FROM OpcionRespuesta o " +
                        "WHERE o.activo = true AND LOWER(o.nombre) LIKE LOWER(:criterio) " +
                        "ORDER BY o.nombre ASC",
                        OpcionRespuesta.class)
                .setParameter("criterio", "%" + criterio.trim() + "%")
                .getResultList();
    }

    // CU021 - 1.A.1 Generar con IA y Paso 3 (mapeo de la Pregunta)
    @Override
    public OpcionRespuesta buscarPorId(Long id) {
        return em.find(OpcionRespuesta.class, id);
    }
}
