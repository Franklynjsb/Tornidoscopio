package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICompetenciaDAO;
import com.tornidoscopio.tp.dao.ICuestionarioDAO;
import com.tornidoscopio.tp.dao.IEmpresaDAO;
import com.tornidoscopio.tp.dao.IPuestoDAO;
import com.tornidoscopio.tp.dominio.*;
import com.tornidoscopio.tp.dto.CompetenciaRequeridaDTO;
import com.tornidoscopio.tp.dto.EmpresaDTO;
import com.tornidoscopio.tp.dto.PuestoDTO;
import com.tornidoscopio.tp.excepciones.CompetenciasNoEvaluablesException;
import com.tornidoscopio.tp.excepciones.EntidadNoEncontradaException;
import com.tornidoscopio.tp.excepciones.PuestoDuplicadoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Gestor de lógica de negocio para puestos o funciones.
 * Incluye las operaciones requeridas por el CU025 (búsqueda de puestos y
 * obtención/validación de competencias requeridas evaluables).
 */
@Service
public class GestorPuestos {

    private static final int MINIMO_PREGUNTAS_POR_FACTOR = 2;
    private static final double PONDERACION_MINIMA = 0;
    private static final double PONDERACION_MAXIMA = 10;

    // GestorPuestos "1" --> "1" IPuestoDAO
    private IPuestoDAO puestoDAO;
    // GestorPuestos "1" --> "1" IEmpresaDAO
    private IEmpresaDAO empresaDAO;
    // GestorPuestos "1" --> "1" ICompetenciaDAO
    private ICompetenciaDAO competenciaDAO;
    // GestorPuestos "1" --> "1" ICuestionarioDAO
    private ICuestionarioDAO cuestionarioDAO;
    // GestorPuestos "1" --> "1" IAuditor
    private IAuditor auditor;

    @Autowired
    public GestorPuestos(IPuestoDAO puestoDAO, IEmpresaDAO empresaDAO, ICompetenciaDAO competenciaDAO, ICuestionarioDAO cuestionarioDAO) {
        this.puestoDAO = puestoDAO;
        this.empresaDAO = empresaDAO;
        this.competenciaDAO = competenciaDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }
    /**
     * CU025 - Paso 8: busca puestos activos que coincidan con el criterio
     * y los retorna mapeados como {@link PuestoDTO}.
     *
     * @param criterios texto de búsqueda (código, nombre o empresa); si es vacío retorna todos los puestos activos
     * @return lista de puestos encontrados
     */
    @Transactional(readOnly = true)
    public List<PuestoDTO> buscarPuestos(String criterios) {
        List<Puesto> listaPuestos = puestoDAO.buscar(criterios);
        return listaPuestos.stream()
                .map(this::armarPuestoDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmpresaDTO> listarEmpresas() {
        return empresaDAO.buscarTodas().stream()
                .map(e -> new EmpresaDTO(e.getId(), e.getNombre()))
                .toList();
    }

    /** CU009 completo en UNA sola transacción: crea el puesto y define sus competencias.
     * Si falla cualquiera de los dos pasos, se deshace todo, no queda un puesto sin competencias.**/
    @Transactional
    public PuestoDTO altaPuesto(PuestoDTO dto, List<CompetenciaRequeridaDTO> competencias) {
        PuestoDTO creado = nuevoPuesto(dto);
        definirCompetencias(creado.getId(), competencias);
        return creado;
    }

    public PuestoDTO nuevoPuesto(PuestoDTO p) {
        List<String> omisiones = validarOmisiones(p);
        if (!omisiones.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", omisiones));
        }
        normalizar(p);
        validarDuplicados(p);
        Puesto puesto = mapearPuesto(p);
        puestoDAO.crear(puesto);
        return armarPuestoDTO(puesto);
    }

    public void modificarPuesto(PuestoDTO p) {
    }

    public void eliminarPuesto(Long idPuesto) {
    }

    @Transactional
    public void definirCompetencias(Long idPuesto, List<CompetenciaRequeridaDTO> c) {
        List<String> errores = validarCompetencias(c);
        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errores));
        }
        Puesto puesto = puestoDAO.buscarPorId(idPuesto);
        if (puesto == null) {
            throw new EntidadNoEncontradaException("No se encontró el puesto con id " + idPuesto);
        }

        List<CompetenciaRequerida> nuevas = new ArrayList<>();
        for (CompetenciaRequeridaDTO dto : c) {
            CompetenciaRequerida cr = new CompetenciaRequerida();
            // Lado dueño de la relación (Puesto.competenciasRequeridas es mappedBy = "puesto")
            cr.setPuesto(puesto);
            cr.setCompetencia(competenciaDAO.buscarPorId(dto.getIdCompetencia()));
            cr.setPuntajeMinimoRequerido(dto.getPuntajeMinimoRequerido());
            nuevas.add(cr);
        }

        // orphanRemoval = true: se modifica la colección existente en lugar de reemplazarla
        if (puesto.getCompetenciasRequeridas() == null) {
            puesto.setCompetenciasRequeridas(new ArrayList<>());
        } else {
            puesto.getCompetenciasRequeridas().clear();
        }
        puesto.getCompetenciasRequeridas().addAll(nuevas);
        puestoDAO.modificar(puesto);
    }

    public Boolean tieneCuestionariosGenerados(Long idPuesto) {
        return null;
    }

    /** CU009 - Flujo 2.A: devuelve TODAS las omisiones juntas. **/
    public List<String> validarOmisiones(PuestoDTO dto) {
        List<String> errores = new ArrayList<>();
        if (dto == null) {
            errores.add("Debe ingresar los datos del puesto");
            return errores;
        }
        if (estaVacio(dto.getCodigo())) {
            errores.add("Debe ingresar el código");
        }
        if (estaVacio(dto.getNombre())) {
            errores.add("Debe ingresar el nombre del puesto");
        }
        if (estaVacio(dto.getDescripcion())) {
            errores.add("Debe ingresar la descripción");
        }
        if (dto.getIdEmpresa() == null) {
            errores.add("Debe seleccionar la empresa");
        }
        return errores;
    }

    /**CU009: Al menos una competencia. Cada competencia está una sola vez por puesto
     * y las ponderaciones van entre 0 y 10. **/
    @Transactional(readOnly = true)
    public List<String> validarCompetencias(List<CompetenciaRequeridaDTO> competencias) {
        List<String> errores = new ArrayList<>();
        if (competencias == null || competencias.isEmpty()) {
            errores.add("Debe definir al menos una competencia con su ponderación");
            return errores;
        }
        Set<Long> vistas = new HashSet<>();
        for (CompetenciaRequeridaDTO c : competencias) {
            if (c == null || c.getIdCompetencia() == null) {
                errores.add("Hay una competencia sin seleccionar");
                continue;
            }
            Competencia comp = competenciaDAO.buscarPorId(c.getIdCompetencia());
            if (comp == null || !Boolean.TRUE.equals(comp.getActivo())) {
                errores.add("La competencia con id " + c.getIdCompetencia() + " no existe o no está activa");
                continue;
            }
            if (!vistas.add(c.getIdCompetencia())) {
                errores.add("La competencia " + comp.getNombre() + " está repetida (cada competencia puede existir una sola vez por puesto)");
            }
            Double ponderacion = c.getPuntajeMinimoRequerido();
            if (ponderacion == null) {
                errores.add("Debe ingresar la ponderación de la competencia " + comp.getNombre());
            } else if (ponderacion < PONDERACION_MINIMA || ponderacion > PONDERACION_MAXIMA) {
                errores.add("La ponderación de " + comp.getNombre() + " debe estar entre 0 y 10");
            }
        }
        return errores;
    }
    /**
     * CU025 - Paso 9 y Flujo Alternativo 9.A: recupera las competencias requeridas
     * de un puesto y valida que cada una posea al menos un factor activo con 2 o más
     * preguntas activas.
     *
     * @param idPuesto identificador del puesto seleccionado
     * @return lista de competencias requeridas con su puntaje mínimo requerido
     * @throws IllegalArgumentException          si {@code idPuesto} es nulo
     * @throws EntidadNoEncontradaException      si el puesto no existe o está inactivo
     * @throws CompetenciasNoEvaluablesException si alguna competencia no posee un factor evaluable (9.A)
     */
    @Transactional(readOnly = true)
    public List<CompetenciaRequeridaDTO> obtenerCompetenciasRequeridas(Long idPuesto) {
        if (idPuesto == null) {
            throw new IllegalArgumentException("Debe seleccionar un puesto");
        }

        Puesto puesto = Optional.ofNullable(puestoDAO.buscarPorId(idPuesto))
                .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                .orElseThrow(() -> new EntidadNoEncontradaException(
                        "No se encontró un puesto activo con id " + idPuesto));

        List<CompetenciaRequerida> listaCompReq = Optional.ofNullable(puesto.getCompetenciasRequeridas())
                .orElse(List.of());

        List<String> listaSinFactor = validarFactoresEvaluables(listaCompReq);
        if (!listaSinFactor.isEmpty()) {
            throw new CompetenciasNoEvaluablesException(listaSinFactor);
        }

        return listaCompReq.stream()
                .map(this::armarCompetenciaRequeridaDTO)
                .toList();
    }

    /**
     * CU025 - Validación 9.A: verifica que cada competencia requerida posea al menos
     * un factor activo con al menos {@value #MINIMO_PREGUNTAS_POR_FACTOR} preguntas activas.
     *
     * @param list lista de competencias requeridas del puesto
     * @return nombres de las competencias que no pueden ser evaluadas (lista vacía si todas son válidas)
     */
    private List<String> validarFactoresEvaluables(List<CompetenciaRequerida> list) {
        List<String> listaSinFactor = new ArrayList<>();

        for (CompetenciaRequerida cr : list) {
            Competencia comp = cr.getCompetencia();
            if (comp == null) {
                continue;
            }

            List<Factor> listaFactores = Optional.ofNullable(comp.getFactores()).orElse(List.of());

            boolean tieneFactorEvaluable = !Boolean.FALSE.equals(comp.getActivo())
                    && listaFactores.stream()
                    .filter(f -> Boolean.TRUE.equals(f.getActivo()))
                    .anyMatch(f -> {
                        Integer cantActivas = f.cantidadPreguntasActivas();
                        return cantActivas != null && cantActivas >= MINIMO_PREGUNTAS_POR_FACTOR;
                    });

            if (!tieneFactorEvaluable) {
                listaSinFactor.add(comp.getNombre());
            }
        }

        return listaSinFactor;
    }

    /**
     * Convierte un Puesto en un PuestoDTO para mostrarlo en pantalla.
     * Además de los datos del puesto, calcula dos cantidades a partir de sus cuestionarios
     * CU028 - Paso 4, columnas "Candidatos" y "Evaluaciones Completas":
     * cantCandidatos: total de cuestionarios del puesto (uno por candidato evaluado).
     * cantEvaluacionesCompletas: cuántos de esos cuestionarios están en estado COMPLETO.
     * @param p puesto a convertir
     * @return DTO con los datos del puesto y sus cantidades
     */

    private PuestoDTO armarPuestoDTO(Puesto p) {
        // Un cuestionario por cada candidato evaluado en este puesto
        List<Cuestionario> listaCuestionarios = cuestionarioDAO.buscarPorPuesto(p.getId());
        int cantCandidatos = listaCuestionarios.size();
        // Se cuentan solo los cuestionarios que el candidato terminó de responder
        int cantEvaluacionesCompletas = 0;
        for (Cuestionario q : listaCuestionarios) {
            if (q.getEstado() == EstadoCuestionario.COMPLETO) {
                cantEvaluacionesCompletas = cantEvaluacionesCompletas + 1;
            }
        }
        // La empresa puede ser null: en ese caso se evita un NullPointerException
        // y los datos de la empresa quedan en null
        Long idEmpresa = null;
        String nombreEmpresa = null;
        if (p.getEmpresa() != null) {
            idEmpresa = p.getEmpresa().getId();
            nombreEmpresa = p.getEmpresa().getNombre();
        }
        return PuestoDTO.builder()
                .id(p.getId())
                .codigo(p.getCodigo())
                .nombre(p.getNombre())
                .descripcion(p.getDescripcion())
                .idEmpresa(idEmpresa)
                .nombreEmpresa(nombreEmpresa)
                .cantCandidatos(cantCandidatos)
                .cantEvaluacionesCompletas(cantEvaluacionesCompletas)
                .build();
    }

    /**CU009 - Flujo 2.B: verifica que no existan puestos con el mismo código y/o nombre. **/
    private void validarDuplicados(PuestoDTO dto) {
        List<String> conflictos = new ArrayList<>();
        if (puestoDAO.existePorCodigo(dto.getCodigo())) {
            conflictos.add("Ya existe un puesto con el código " + dto.getCodigo());
        }
        if (puestoDAO.existePorNombre(dto.getNombre())) {
            conflictos.add("Ya existe un puesto con el nombre " + dto.getNombre());
        }
        if (!conflictos.isEmpty()) {
            throw new PuestoDuplicadoException(String.join(". ", conflictos));
        }
    }

    /** CU009: los datos literales se ingresan SIEMPRE en mayúsculas.**/
    private void normalizar(PuestoDTO dto) {
        dto.setCodigo(aMayusculas(dto.getCodigo()));
        dto.setNombre(aMayusculas(dto.getNombre()));
        dto.setDescripcion(aMayusculas(dto.getDescripcion()));
    }

    private String aMayusculas(String s) {
        if (s == null) {
            return null;
        }
        return s.trim().toUpperCase(Locale.ROOT);
    }

    private boolean estaVacio(String s) {
        return s == null || s.isBlank();
    }

    private Puesto mapearPuesto(PuestoDTO dto) {
        Empresa empresa = empresaDAO.buscarPorId(dto.getIdEmpresa());
        if (empresa == null) {
            throw new EntidadNoEncontradaException("No se encontró la empresa con id " + dto.getIdEmpresa());
        }
        Puesto puesto = new Puesto();
        puesto.setCodigo(dto.getCodigo());
        puesto.setNombre(dto.getNombre());
        puesto.setDescripcion(dto.getDescripcion());
        puesto.setEmpresa(empresa);
        puesto.setActivo(true);
        puesto.setCompetenciasRequeridas(new ArrayList<>());
        return puesto;
    }

    /**
     * Convierte una CompetenciaRequerida (competencia de un puesto con su puntaje
     * mínimo) en un CompetenciaRequeridaDTO.
     * Toma el id y el nombre de la competencia, y el puntaje mínimo que el puesto exige en ella.
     */
    private CompetenciaRequeridaDTO armarCompetenciaRequeridaDTO(CompetenciaRequerida cr) {
        Competencia comp = cr.getCompetencia();
        return CompetenciaRequeridaDTO.builder()
                .idCompetencia(comp.getId())
                .nombreCompetencia(comp.getNombre())
                // Puntaje mínimo que debe alcanzar un candidato en esta competencia para el puesto
                .puntajeMinimoRequerido(cr.getPuntajeMinimoRequerido())
                .build();
    }
}
