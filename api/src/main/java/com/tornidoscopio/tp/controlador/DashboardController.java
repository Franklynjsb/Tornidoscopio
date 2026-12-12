package com.tornidoscopio.tp.controlador;

import com.tornidoscopio.tp.dominio.EstadoCuestionario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controlador REST para las métricas reales del Panel Principal.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @PersistenceContext
    private EntityManager em;

    @GetMapping("/resumen")
    @Transactional(readOnly = true)
    public Map<String, Long> obtenerResumen() {
        Long puestosActivos = em.createQuery(
                        "SELECT COUNT(p) FROM Puesto p WHERE p.activo = true",
                        Long.class)
                .getSingleResult();

        Long preguntasRegistradas = em.createQuery(
                        "SELECT COUNT(p) FROM Pregunta p WHERE p.activo = true",
                        Long.class)
                .getSingleResult();

        Long candidatosEnEvaluacion = em.createQuery(
                        "SELECT COUNT(c) FROM Cuestionario c WHERE c.puesto.activo = true",
                        Long.class)
                .getSingleResult();

        Long cuestionariosCompletos = em.createQuery(
                        "SELECT COUNT(c) FROM Cuestionario c " +
                        "WHERE c.puesto.activo = true AND c.estado = :estado",
                        Long.class)
                .setParameter("estado", EstadoCuestionario.COMPLETO)
                .getSingleResult();

        Map<String, Long> resumen = new LinkedHashMap<>();
        resumen.put("puestosActivos", puestosActivos);
        resumen.put("preguntasRegistradas", preguntasRegistradas);
        resumen.put("candidatosEnEvaluacion", candidatosEnEvaluacion);
        resumen.put("cuestionariosCompletos", cuestionariosCompletos);
        return resumen;
    }
}
