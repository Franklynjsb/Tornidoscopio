package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.IItemOpcionDAO;
import com.tornidoscopio.tp.dao.IOpcionRespuestaDAO;
import com.tornidoscopio.tp.dominio.ItemOpcion;
import com.tornidoscopio.tp.dominio.OpcionRespuesta;
import com.tornidoscopio.tp.dto.ItemOpcionDTO;
import com.tornidoscopio.tp.dto.OpcionRespuestaDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Gestor de lógica de negocio para Opciones de Respuesta (CU024 y CU029).
 */
@Service
public class GestorOpcionesRespuesta {

    private static final int LONGITUD_MAXIMA_NOMBRE = 150;
    private static final int LONGITUD_MAXIMA_DESCRIPCION_ITEM = 255;
    private static final int MINIMO_ITEMS = 2;

    // GestorOpcionesRespuesta "1" --> "1" IOpcionRespuestaDAO
    private IOpcionRespuestaDAO opcionRespuestaDAO;
    // GestorOpcionesRespuesta "1" --> "1" IItemOpcionDAO
    private IItemOpcionDAO itemOpcionDAO;
    // GestorOpcionesRespuesta "1" --> "1" IAuditor
    private IAuditor auditor;

    @Autowired
    public GestorOpcionesRespuesta(IOpcionRespuestaDAO opcionRespuestaDAO, IItemOpcionDAO itemOpcionDAO) {
        this.opcionRespuestaDAO = opcionRespuestaDAO;
        this.itemOpcionDAO = itemOpcionDAO;
    }

    /**
     * CU024 (Pasos 3 y 4) y CU021: busca opciones de respuesta activas cuyo nombre
     * contenga el criterio indicado. Si el criterio es nulo o vacío retorna todas.
     */
    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> buscar(String criterios) {
        List<OpcionRespuesta> listaOpciones = opcionRespuestaDAO.buscar(criterios);
        List<OpcionRespuestaDTO> listaOpcionRespuestaDTO = new ArrayList<>();

        for (OpcionRespuesta o : listaOpciones) {
            OpcionRespuestaDTO opcDTO = armarOpcionRespuestaDTO(o);
            listaOpcionRespuestaDTO.add(opcDTO);
        }

        return listaOpcionRespuestaDTO;
    }

    /**
     * CU029 - Dar de alta Opción de Respuesta:
     * Valida omisiones (2.A), nombre único (2.B), orden de visualización consecutivo desde 1 (2.C)
     * y descripciones de ítems no repetidas (2.D), y persiste la nueva opción con sus ítems.
     */
    @Transactional
    public void alta(OpcionRespuestaDTO dto) {
        // ---- Flujo Alternativo 2.A: validar TODAS las omisiones de datos obligatorios ----
        List<String> omisiones = new ArrayList<>();
        if (dto == null) {
            omisiones.add("Debe ingresar el nombre de la opción de respuesta");
            omisiones.add("Debe ingresar la descripción de la opción de respuesta");
            omisiones.add("Debe ingresar la lista de opciones (al menos " + MINIMO_ITEMS + " ítems)");
            throw new ReglaNegocioException("OMISIONES", "Faltan datos obligatorios", omisiones);
        }

        if (dto.getNombre() == null || dto.getNombre().isBlank()) {
            omisiones.add("Debe ingresar el nombre de la opción de respuesta");
        }
        if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            omisiones.add("Debe ingresar la descripción de la opción de respuesta");
        }

        List<ItemOpcionDTO> itemsDTO = dto.getItems();
        if (itemsDTO == null || itemsDTO.isEmpty()) {
            omisiones.add("Debe ingresar la lista de opciones (al menos " + MINIMO_ITEMS + " ítems)");
        } else {
            if (itemsDTO.size() < MINIMO_ITEMS) {
                omisiones.add("La opción de respuesta debe contener al menos " + MINIMO_ITEMS + " ítems");
            }
            for (int i = 0; i < itemsDTO.size(); i++) {
                ItemOpcionDTO item = itemsDTO.get(i);
                int nroFila = i + 1;
                if (item == null || item.getOrdenVisualizacion() == null) {
                    omisiones.add("Debe ingresar el orden de visualización en la opción #" + nroFila);
                }
                if (item == null || item.getDescripcion() == null || item.getDescripcion().isBlank()) {
                    omisiones.add("Debe ingresar la descripción en la opción #" + nroFila);
                }
            }
        }

        if (!omisiones.isEmpty()) {
            throw new ReglaNegocioException("OMISIONES", "Faltan datos obligatorios", omisiones);
        }

        // ---- Validación de longitudes máximas según esquema SQL ----
        List<String> excedidos = new ArrayList<>();
        String nombreNormalizado = dto.getNombre().trim().toUpperCase();
        if (nombreNormalizado.length() > LONGITUD_MAXIMA_NOMBRE) {
            excedidos.add("El nombre de la opción de respuesta no puede superar los "
                    + LONGITUD_MAXIMA_NOMBRE + " caracteres");
        }
        for (int i = 0; i < itemsDTO.size(); i++) {
            String descItem = itemsDTO.get(i).getDescripcion().trim().toUpperCase();
            if (descItem.length() > LONGITUD_MAXIMA_DESCRIPCION_ITEM) {
                excedidos.add("La descripción de la opción #" + (i + 1)
                        + " no puede superar los " + LONGITUD_MAXIMA_DESCRIPCION_ITEM + " caracteres");
            }
        }
        if (!excedidos.isEmpty()) {
            throw new ReglaNegocioException("LONGITUD_MAXIMA", "Uno o más campos superan la longitud máxima", excedidos);
        }

        // ---- Flujo Alternativo 2.B: el nombre ya existe ----
        List<OpcionRespuesta> existentes = opcionRespuestaDAO.buscar(nombreNormalizado);
        boolean nombreYaExiste = existentes != null && existentes.stream()
                .anyMatch(o -> o.getNombre() != null && o.getNombre().trim().equalsIgnoreCase(nombreNormalizado));
        if (nombreYaExiste) {
            throw new ReglaNegocioException(
                    "OPCION_DUPLICADA",
                    "Ya existe una opción de respuesta con el nombre \"" + nombreNormalizado + "\".",
                    null
            );
        }

        // ---- Flujo Alternativo 2.C: el orden de visualización no es consecutivo (1, 2, ..., N) ----
        List<Integer> ordenesOrdenados = itemsDTO.stream()
                .map(ItemOpcionDTO::getOrdenVisualizacion)
                .sorted()
                .toList();
        for (int i = 0; i < ordenesOrdenados.size(); i++) {
            if (ordenesOrdenados.get(i) != i + 1) {
                throw new ReglaNegocioException(
                        "ORDEN_NO_CONSECUTIVO",
                        "El orden de visualización no es consecutivo. Debe comenzar en 1 y continuar sin saltos ni repetidos (1 a "
                                + ordenesOrdenados.size() + ").",
                        null
                );
            }
        }

        // ---- Flujo Alternativo 2.D: la descripción de opción está más de una vez ----
        Set<String> descripcionesVistas = new HashSet<>();
        for (ItemOpcionDTO item : itemsDTO) {
            String descNormalizada = item.getDescripcion().trim().toUpperCase();
            if (!descripcionesVistas.add(descNormalizada)) {
                throw new ReglaNegocioException(
                        "DESCRIPCION_REPETIDA",
                        "La descripción de opción \"" + descNormalizada
                                + "\" está repetida más de una vez en la Opción de Respuesta.",
                        null
                );
            }
        }

        // ---- Paso 3: registrar la nueva opción de respuesta y sus ítems ----
        OpcionRespuesta nuevaOpcion = mapearOpcionRespuesta(dto);
        opcionRespuestaDAO.crear(nuevaOpcion);
        dto.setId(nuevaOpcion.getId());
        dto.setNombre(nuevaOpcion.getNombre());
        dto.setDescripcion(nuevaOpcion.getDescripcion());
    }

    public void modificar(OpcionRespuestaDTO dto) {
    }

    public void eliminar(Long id) {
    }

    private OpcionRespuestaDTO armarOpcionRespuestaDTO(OpcionRespuesta o) {
        Long id = o.getId();
        String nombre = o.getNombre();
        String descripcion = o.getDescripcion();

        // Busca los ItemOpcion asociados a la OpcionRespuesta
        List<ItemOpcion> listaItems = itemOpcionDAO.buscarPorOpcion(id);
        List<ItemOpcionDTO> listaItemOpcionDTO = new ArrayList<>();

        for (ItemOpcion i : listaItems) {
            ItemOpcionDTO itemDTO = new ItemOpcionDTO(i.getId(), i.getOrdenVisualizacion(), i.getDescripcion());
            listaItemOpcionDTO.add(itemDTO);
        }

        return new OpcionRespuestaDTO(id, nombre, descripcion, listaItemOpcionDTO);
    }

    // CU029 - Paso 3: mapea el DTO a entidad normalizando literales a mayúsculas y ordenando los ítems
    private OpcionRespuesta mapearOpcionRespuesta(OpcionRespuestaDTO dto) {
        OpcionRespuesta opcion = OpcionRespuesta.builder()
                .nombre(dto.getNombre().trim().toUpperCase())
                .descripcion(dto.getDescripcion().trim().toUpperCase())
                .activo(true)
                .build();

        List<ItemOpcion> items = dto.getItems().stream()
                .sorted(Comparator.comparing(ItemOpcionDTO::getOrdenVisualizacion))
                .map(itemDTO -> ItemOpcion.builder()
                        .ordenVisualizacion(itemDTO.getOrdenVisualizacion())
                        .descripcion(itemDTO.getDescripcion().trim().toUpperCase())
                        .opcionRespuesta(opcion)
                        .build())
                .toList();

        opcion.setItems(new ArrayList<>(items));
        return opcion;
    }
}
