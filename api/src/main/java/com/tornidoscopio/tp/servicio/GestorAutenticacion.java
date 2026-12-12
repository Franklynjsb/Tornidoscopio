package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICandidatoDAO;
import com.tornidoscopio.tp.dao.ICuestionarioDAO;
import com.tornidoscopio.tp.dominio.Candidato;
import com.tornidoscopio.tp.dominio.Cuestionario;
import com.tornidoscopio.tp.dominio.EstadoCuestionario;
import com.tornidoscopio.tp.dominio.TipoDocumento;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorAutenticacion {

    private static final String MSG_CONSULTOR_INVALIDO =
            "El usuario o la contraseña no son válidos";
    private static final String MSG_CANDIDATO_INVALIDO =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";

    private final IServicioAutenticacion servicioAutenticacion;
    private final ICandidatoDAO candidatoDAO;
    private final ICuestionarioDAO cuestionarioDAO;

    @Autowired
    public GestorAutenticacion(
            IServicioAutenticacion servicioAutenticacion,
            ICandidatoDAO candidatoDAO,
            ICuestionarioDAO cuestionarioDAO) {
        this.servicioAutenticacion = servicioAutenticacion;
        this.candidatoDAO = candidatoDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }

    public Boolean loginConsultor(String u, String p) {
        if (!Boolean.TRUE.equals(servicioAutenticacion.validarUsuario(u, p))) {
            throw new ReglaNegocioException(MSG_CONSULTOR_INVALIDO);
        }
        return true;
    }

    @Transactional(readOnly = true)
    public Boolean loginCandidato(TipoDocumento t, String d, String c) {
        if (t == null || d == null || d.isBlank() || c == null || c.isBlank()) {
            throw new ReglaNegocioException(MSG_CANDIDATO_INVALIDO);
        }

        Cuestionario cuestionario = cuestionarioDAO.buscarPorClaveIngreso(c.trim());
        if (cuestionario == null || cuestionario.getCandidato() == null) {
            throw new ReglaNegocioException(MSG_CANDIDATO_INVALIDO);
        }

        Candidato candidato = cuestionario.getCandidato();
        boolean candidatoValido = !Boolean.TRUE.equals(candidato.getEliminado())
                && t == candidato.getTipoDocumento()
                && d.trim().equals(candidato.getNroDocumento());

        boolean estadoValido = cuestionario.getEstado() == EstadoCuestionario.ACTIVO
                || cuestionario.getEstado() == EstadoCuestionario.EN_PROCESO;

        if (!candidatoValido || !estadoValido) {
            throw new ReglaNegocioException(MSG_CANDIDATO_INVALIDO);
        }

        return true;
    }
}
