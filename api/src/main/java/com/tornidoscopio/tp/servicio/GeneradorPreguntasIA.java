package com.tornidoscopio.tp.servicio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tornidoscopio.tp.dominio.Competencia;
import com.tornidoscopio.tp.dominio.Factor;
import com.tornidoscopio.tp.dominio.ItemOpcion;
import com.tornidoscopio.tp.dominio.OpcionRespuesta;
import com.tornidoscopio.tp.dto.PreguntaSugeridaDTO;
import com.tornidoscopio.tp.excepciones.ServicioIAException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adaptador concreto del servicio externo de IA (Patrón Adapter - CU033).
 * Invoca la Interactions API de Google Gemini con salida JSON estructurada
 * para sugerir una pregunta cerrada de opción única acorde a la competencia,
 * el factor y las opciones de respuesta seleccionadas.
 */
@Component
public class GeneradorPreguntasIA implements IServicioIA {

    private static final Logger log = LoggerFactory.getLogger(GeneradorPreguntasIA.class);
    private static final int MAX_LEN_NOMBRE = 150;
    private static final String SYSTEM_INSTRUCTION =
            "Eres un especialista en Recursos Humanos y evaluación de perfiles TIC para la consultora Capit@l Humano. " +
            "Generas preguntas cerradas de selección única (multiple-choice) claras, profesionales y en español, " +
            "coherentes con la competencia, el factor y las opciones de respuesta indicadas. " +
            "Responde siempre en MAYÚSCULAS respetando estrictamente el esquema JSON solicitado.";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final List<String> modelos;
    private final String apiUrl;

    @Autowired
    public GeneradorPreguntasIA(
            ObjectMapper objectMapper,
            @Value("${ia.gemini.api-key:${GEMINI_API_KEY:}}") String apiKey,
            @Value("${ia.gemini.model:gemini-3.5-flash-lite}") String model,
            @Value("${ia.gemini.fallback-models:gemini-3.1-flash-lite,gemini-4-hydrogen}") String fallbackModels,
            @Value("${ia.gemini.url:https://generativelanguage.googleapis.com/v1/interactions}") String apiUrl) {
        this(crearRestClientPorDefecto(), objectMapper, apiKey, armarListaModelos(model, fallbackModels), apiUrl);
    }

    GeneradorPreguntasIA(
            RestClient restClient,
            ObjectMapper objectMapper,
            String apiKey,
            List<String> modelos,
            String apiUrl) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.modelos = modelos;
        this.apiUrl = apiUrl;
    }

    private static List<String> armarListaModelos(String primary, String fallbacks) {
        Set<String> ordenados = new LinkedHashSet<>();
        if (primary != null && !primary.isBlank()) {
            ordenados.add(primary.trim());
        }
        if (fallbacks != null && !fallbacks.isBlank()) {
            Arrays.stream(fallbacks.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .forEach(ordenados::add);
        }
        return new ArrayList<>(ordenados);
    }

    private static RestClient crearRestClientPorDefecto() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(30));
        return RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public PreguntaSugeridaDTO generarPregunta(Competencia c, Factor f, String descripcion, OpcionRespuesta opc) {
        if (c == null || f == null || opc == null) {
            throw new IllegalArgumentException("Debe seleccionar Competencia, Factor y Opción de Respuesta válidos.");
        }
        if (apiKey == null || apiKey.isBlank()) {
            log.error("CU033: GEMINI_API_KEY no configurada en el entorno.");
            throw new ServicioIAException(ServicioIAException.MENSAJE_DEFAULT);
        }

        Exception ultimoError = null;
        for (String modeloActual : modelos) {
            try {
                Map<String, Object> body = construirRequestBody(modeloActual, c, f, descripcion, opc);

                String rawResponse = restClient.post()
                        .uri(apiUrl)
                        .header("x-goog-api-key", apiKey.trim())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                return parsearRespuesta(rawResponse);
            } catch (Exception ex) {
                ultimoError = ex;
                log.warn("CU033: fallo al invocar Gemini API (modelo={}): {}", modeloActual, ex.getMessage());
            }
        }

        log.error("CU033: no se pudo generar la pregunta con ninguno de los modelos configurados {}.", modelos, ultimoError);
        throw new ServicioIAException(ServicioIAException.MENSAJE_DEFAULT, ultimoError);
    }

    private Map<String, Object> construirRequestBody(
            String modeloActual,
            Competencia c,
            Factor f,
            String descripcion,
            OpcionRespuesta opc) {

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("nombrePregunta", Map.of(
                "type", "string",
                "description", "Título corto y representativo de la pregunta en MAYÚSCULAS (máximo 100 caracteres)."
        ));
        properties.put("enunciado", Map.of(
                "type", "string",
                "description", "Texto completo de la pregunta cerrada en MAYÚSCULAS, redactada para responderse con las opciones dadas."
        ));
        properties.put("descripcion", Map.of(
                "type", "string",
                "description", "Breve descripción en MAYÚSCULAS de qué aspecto del factor evalúa esta pregunta."
        ));

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of("nombrePregunta", "enunciado", "descripcion"));
        schema.put("additionalProperties", false);

        Map<String, Object> responseFormat = new LinkedHashMap<>();
        responseFormat.put("type", "text");
        responseFormat.put("mime_type", "application/json");
        responseFormat.put("schema", schema);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", modeloActual);
        body.put("store", false);
        body.put("system_instruction", SYSTEM_INSTRUCTION);
        body.put("input", construirPrompt(c, f, descripcion, opc));
        body.put("response_format", responseFormat);
        return body;
    }

    private String construirPrompt(Competencia c, Factor f, String descripcion, OpcionRespuesta opc) {
        StringBuilder sb = new StringBuilder();
        sb.append("Genera UNA pregunta de evaluación de candidatos para los siguientes parámetros:\n");
        sb.append("- Competencia: ").append(c.getNombre());
        if (c.getDescripcion() != null && !c.getDescripcion().isBlank()) {
            sb.append(" (").append(c.getDescripcion()).append(")");
        }
        sb.append("\n");

        sb.append("- Factor: ").append(f.getNombre());
        if (f.getDescripcion() != null && !f.getDescripcion().isBlank()) {
            sb.append(" (").append(f.getDescripcion()).append(")");
        }
        sb.append("\n");

        sb.append("- Opción de Respuesta: ").append(opc.getNombre());
        if (opc.getDescripcion() != null && !opc.getDescripcion().isBlank()) {
            sb.append(" (").append(opc.getDescripcion()).append(")");
        }
        sb.append("\n");

        if (opc.getItems() != null && !opc.getItems().isEmpty()) {
            String itemsTexto = opc.getItems().stream()
                    .sorted(Comparator.comparing(ItemOpcion::getOrdenVisualizacion,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(ItemOpcion::getDescripcion)
                    .filter(d -> d != null && !d.isBlank())
                    .collect(Collectors.joining(", "));
            if (!itemsTexto.isEmpty()) {
                sb.append("- Ítems posibles de respuesta: ").append(itemsTexto).append("\n");
            }
        }

        if (descripcion != null && !descripcion.isBlank()) {
            sb.append("- Enfoque o descripción sugerida por el consultor: ").append(descripcion.trim()).append("\n");
        }

        sb.append("\nRequisitos:\n");
        sb.append("1. La pregunta debe poder responderse de forma natural eligiendo UNA de las opciones indicadas.\n");
        sb.append("2. Devuelve nombrePregunta (conciso, <= 150 caracteres), enunciado y descripcion, todos en español y en MAYÚSCULAS.\n");
        return sb.toString();
    }

    private PreguntaSugeridaDTO parsearRespuesta(String rawResponse) throws Exception {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new ServicioIAException(ServicioIAException.MENSAJE_DEFAULT);
        }

        JsonNode root = objectMapper.readTree(rawResponse);
        String jsonTexto = extraerTextoModelo(root);
        if (jsonTexto == null || jsonTexto.isBlank()) {
            throw new ServicioIAException(ServicioIAException.MENSAJE_DEFAULT);
        }

        JsonNode sugeridaNode = objectMapper.readTree(jsonTexto);
        String nombrePregunta = normalizar(sugeridaNode.path("nombrePregunta").asText(""));
        String enunciado = normalizar(sugeridaNode.path("enunciado").asText(""));
        String desc = normalizar(sugeridaNode.path("descripcion").asText(""));

        if (nombrePregunta.isEmpty() || enunciado.isEmpty()) {
            throw new ServicioIAException(ServicioIAException.MENSAJE_DEFAULT);
        }

        if (nombrePregunta.length() > MAX_LEN_NOMBRE) {
            nombrePregunta = nombrePregunta.substring(0, MAX_LEN_NOMBRE).trim();
        }

        return PreguntaSugeridaDTO.builder()
                .nombrePregunta(nombrePregunta)
                .enunciado(enunciado)
                .descripcion(desc)
                .build();
    }

    private String extraerTextoModelo(JsonNode root) {
        JsonNode steps = root.path("steps");
        if (!steps.isArray()) {
            return null;
        }
        StringBuilder texto = new StringBuilder();
        for (JsonNode step : steps) {
            if ("model_output".equals(step.path("type").asText())) {
                JsonNode content = step.path("content");
                if (content.isArray()) {
                    for (JsonNode part : content) {
                        if ("text".equals(part.path("type").asText())) {
                            texto.append(part.path("text").asText(""));
                        }
                    }
                }
            }
        }
        return texto.toString().trim();
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase();
    }
}
