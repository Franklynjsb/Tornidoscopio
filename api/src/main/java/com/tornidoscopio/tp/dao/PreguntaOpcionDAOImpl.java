package com.tornidoscopio.tp.dao;

import com.tornidoscopio.tp.dominio.ItemOpcion;
import com.tornidoscopio.tp.dominio.Pregunta;
import com.tornidoscopio.tp.dominio.PreguntaOpcion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PreguntaOpcionDAOImpl implements IPreguntaOpcionDAO {

    @PersistenceContext
    private EntityManager em;

    // CU021 - asignarOpciones: persiste la ponderación de un ItemOpcion para la Pregunta.
    // La PreguntaOpcion llega con referencias que sólo tienen el id (idPregunta, idItemOpcion),
    // por eso se reemplazan por referencias gestionadas antes de persistir.
    @Override
    public void crear(PreguntaOpcion po) {
        po.setPregunta(em.getReference(Pregunta.class, po.getPregunta().getId()));
        po.setItemOpcion(em.getReference(ItemOpcion.class, po.getItemOpcion().getId()));
        em.persist(po);
    }

    // CU022 - Modificar Pregunta: actualiza la ponderación de un ItemOpcion asociado a una Pregunta.
    @Override
    public void modificar(PreguntaOpcion po) {
        if (po.getId() != null) {
            if (po.getPregunta() != null && po.getPregunta().getId() != null) {
                po.setPregunta(em.getReference(Pregunta.class, po.getPregunta().getId()));
            }
            if (po.getItemOpcion() != null && po.getItemOpcion().getId() != null) {
                po.setItemOpcion(em.getReference(ItemOpcion.class, po.getItemOpcion().getId()));
            }
            em.merge(po);
            return;
        }

        List<PreguntaOpcion> existentes = em.createQuery(
                        "SELECT x FROM PreguntaOpcion x " +
                        "WHERE x.pregunta.id = :idPregunta AND x.itemOpcion.id = :idItemOpcion",
                        PreguntaOpcion.class)
                .setParameter("idPregunta", po.getPregunta().getId())
                .setParameter("idItemOpcion", po.getItemOpcion().getId())
                .getResultList();

        if (!existentes.isEmpty()) {
            PreguntaOpcion existente = existentes.get(0);
            existente.setPonderacion(po.getPonderacion());
            em.merge(existente);
        } else {
            crear(po);
        }
    }

    // CU022 - Modificar Pregunta: elimina la ponderación de un ItemOpcion para una Pregunta.
    @Override
    public void eliminar(Long idPregunta, Long idItemOpcion) {
        List<PreguntaOpcion> encontradas = em.createQuery(
                        "SELECT po FROM PreguntaOpcion po " +
                        "WHERE po.pregunta.id = :idPregunta AND po.itemOpcion.id = :idItemOpcion",
                        PreguntaOpcion.class)
                .setParameter("idPregunta", idPregunta)
                .setParameter("idItemOpcion", idItemOpcion)
                .getResultList();

        for (PreguntaOpcion po : encontradas) {
            em.remove(po);
        }
    }

    // CU022 - Precarga y sincronización de ponderaciones actuales de una Pregunta.
    @Override
    public List<PreguntaOpcion> buscarPorPregunta(Long idPregunta) {
        return em.createQuery(
                        "SELECT po FROM PreguntaOpcion po " +
                        "JOIN FETCH po.itemOpcion io " +
                        "WHERE po.pregunta.id = :idPregunta " +
                        "ORDER BY io.ordenVisualizacion ASC",
                        PreguntaOpcion.class)
                .setParameter("idPregunta", idPregunta)
                .getResultList();
    }
}
