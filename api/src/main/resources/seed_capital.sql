-- ============================================================================
-- DATOS DE PRUEBA (SEED): Capit@l Humano (PostgreSQL 16)
-- ============================================================================

BEGIN;

-- 1. EMPRESAS (4)
INSERT INTO empresa (id_empresa, nombre, cuit) VALUES
(1, 'TECHCORP ARGENTINA S.A.',  '30-71000001-9'),
(2, 'INNOVASOFT S.R.L.',        '30-71000002-7'),
(3, 'PAMPA CLOUD SYSTEMS S.A.', '30-71000003-5'),
(4, 'LITORAL DATA LABS S.R.L.', '30-71000004-3')
ON CONFLICT DO NOTHING;

-- 2. COMPETENCIAS (7: 5 evaluables, 1 activa incompleta para CU025 9.A, 1 inactiva para CU09/CU13)
INSERT INTO competencia (id_competencia, codigo, nombre, descripcion, activo) VALUES
(1, 'CMP-001', 'TRABAJO EN EQUIPO',       'CAPACIDAD PARA COLABORAR ACTIVAMENTE HACIA OBJETIVOS COMUNES.', TRUE),
(2, 'CMP-002', 'LIDERAZGO',               'HABILIDAD PARA GUIAR, MOTIVAR Y DESARROLLAR EQUIPOS DE TRABAJO.', TRUE),
(3, 'CMP-003', 'RESOLUCIÓN DE PROBLEMAS', 'CAPACIDAD PARA ANALIZAR CAUSAS RAÍZ Y PROPONER SOLUCIONES EFECTIVAS.', TRUE),
(4, 'CMP-004', 'COMUNICACIÓN EFECTIVA',   'CLARIDAD Y EMPATÍA AL TRANSMITIR IDEAS TÉCNICAS Y DE NEGOCIO.', TRUE),
(5, 'CMP-005', 'GESTIÓN DEL TIEMPO',      'PLANIFICACIÓN Y PRIORIZACIÓN EFICIENTE DE TAREAS Y PLAZOS.', TRUE),
(6, 'CMP-006', 'ORIENTACIÓN AL CLIENTE',  'VOCACIÓN DE SERVICIO Y FOCO EN LA EXPERIENCIA DEL CLIENTE.', TRUE),
(7, 'CMP-007', 'NEGOCIACIÓN',             'BÚSQUEDA DE ACUERDOS SOSTENIBLES CON CLIENTES Y EQUIPOS.', FALSE)
ON CONFLICT DO NOTHING;

-- 3. FACTORES (12: 10 evaluables, 1 con una sola pregunta en CMP-006, 1 inactivo en CMP-001)
INSERT INTO factor (id_factor, nombre, descripcion, nro_orden, activo, id_competencia) VALUES
(1,  'COOPERACIÓN INTERPERSONAL',    'DISPOSICIÓN A COLABORAR CON PARES DE DISTINTAS ÁREAS.', 1, TRUE,  1),
(2,  'SINERGIA DE EQUIPO',           'APORTE ACTIVO AL CLIMA Y RENDIMIENTO GRUPAL.', 2, TRUE,  1),
(3,  'VISIÓN Y DIRECCIÓN',           'CAPACIDAD PARA ALINEAR AL EQUIPO CON LA ESTRATEGIA.', 1, TRUE,  2),
(4,  'DELEGACIÓN Y EMPOWERMENT',     'ASIGNACIÓN EFECTIVA DE RESPONSABILIDADES Y AUTONOMÍA.', 2, TRUE,  2),
(5,  'DIAGNÓSTICO DE INCIDENTES',    'IDENTIFICACIÓN PRECISA DE CAUSAS EN FALLAS TÉCNICAS.', 1, TRUE,  3),
(6,  'IMPLEMENTACIÓN DE SOLUCIONES', 'EJECUCIÓN PRÁCTICA Y VERIFICACIÓN DE CORRECCIONES.', 2, TRUE,  3),
(7,  'CLARIDAD EXPOSITIVA',          'CAPACIDAD DE EXPLICAR CONCEPTOS COMPLEJOS CON SENCILLEZ.', 1, TRUE,  4),
(8,  'ESCUCHA ACTIVA',               'ATENCIÓN Y COMPRENSIÓN REAL DE LOS INTERLOCUTORES.', 2, TRUE,  4),
(9,  'PRIORIZACIÓN DE TAREAS',       'CRITERIO PARA ORDENAR PENDIENTES SEGÚN URGENCIA E IMPACTO.', 1, TRUE,  5),
(10, 'ESTIMACIÓN Y PLAZOS',          'PRECISIÓN EN COMPROMISOS TEMPORALES DE ENTREGA.', 2, TRUE,  5),
(11, 'ATENCIÓN DE RECLAMOS',         'RESPUESTA EMPÁTICA Y RESOLUTIVA HACIA EL CLIENTE.', 1, TRUE,  6),
(12, 'INTEGRACIÓN MULTICULTURAL',    'ADAPTACIÓN A EQUIPOS DISTRIBUIDOS (FACTOR INACTIVO DE PRUEBA).', 3, FALSE, 1)
ON CONFLICT DO NOTHING;

-- 4. OPCIONES DE RESPUESTA E ÍTEMS (5 escalas: 3 usadas, 1 libre para CU24/CU29, 1 inactiva)
INSERT INTO opcion_respuesta (id_opcion_resp, nombre, descripcion, activo) VALUES
(1, 'VERDADERO / FALSO',    'OPCIÓN DICOTÓMICA DE VERDADERO O FALSO.', TRUE),
(2, 'ESCALA DE VALORACIÓN', 'ESCALA DE 4 NIVELES DESDE MALO HASTA EXCELENTE.', TRUE),
(3, 'ESCALA DE FRECUENCIA', 'ESCALA DE 5 NIVELES DESDE NUNCA HASTA SIEMPRE.', TRUE),
(4, 'NIVEL DE ACUERDO',     'ESCALA LIKERT DE 5 NIVELES (SIN USAR, IDEAL PARA PROBAR CU24).', TRUE),
(5, 'ESCALA BÁSICA 1 A 3',  'ESCALA INACTIVA PARA PROBAR FILTROS EN CU24.', FALSE)
ON CONFLICT DO NOTHING;

INSERT INTO item_opcion (id_item_opcion, id_opcion_resp, orden_visualizacion, descripcion) VALUES
(1,  1, 1, 'VERDADERO'),
(2,  1, 2, 'FALSO'),
(3,  2, 1, 'MALO'),
(4,  2, 2, 'REGULAR'),
(5,  2, 3, 'BUENO'),
(6,  2, 4, 'EXCELENTE'),
(7,  3, 1, 'NUNCA'),
(8,  3, 2, 'RARA VEZ'),
(9,  3, 3, 'A VECES'),
(10, 3, 4, 'FRECUENTEMENTE'),
(11, 3, 5, 'SIEMPRE'),
(12, 4, 1, 'TOTALMENTE EN DESACUERDO'),
(13, 4, 2, 'EN DESACUERDO'),
(14, 4, 3, 'NEUTRAL'),
(15, 4, 4, 'DE ACUERDO'),
(16, 4, 5, 'TOTALMENTE DE ACUERDO'),
(17, 5, 1, 'BAJO'),
(18, 5, 2, 'MEDIO'),
(19, 5, 3, 'ALTO')
ON CONFLICT DO NOTHING;

-- 5. PREGUNTAS (22: 20 en factores evaluables, 1 en factor incompleto, 1 inactiva)
-- Nota: Preguntas 5..8 (CMP-002) y 17..20 (CMP-005) NO están en ningún cuestionario,
-- ideales para probar modificación y baja en CU22/CU23 sin restricciones.
INSERT INTO pregunta (id_pregunta, nombre, enunciado, descripcion, activo, id_factor, id_opcion_resp) VALUES
(1,  'COOPERACIÓN EN ENTREGAS',    '¿COOPERA ACTIVAMENTE CON OTROS EQUIPOS CUANDO HAY ENTREGAS CRÍTICAS?', 'EVALÚA COOPERACIÓN INTERPERSONAL.', TRUE,  1,  1),
(2,  'APOYO A COMPAÑEROS',         '¿CÓMO CALIFICA SU DISPOSICIÓN PARA ASISTIR A COMPAÑEROS ANTE BLOQUEOS?', 'EVALÚA DISPOSICIÓN DE AYUDA.', TRUE,  1,  2),
(3,  'CLIMA DE EQUIPO',            '¿CÓMO CALIFICA SU APORTE AL CLIMA COLABORATIVO DEL EQUIPO?', 'EVALÚA SINERGIA DE EQUIPO.', TRUE,  2,  2),
(4,  'OBJETIVOS COMPARTIDOS',      '¿PRIORIZA EL LOGRO GRUPAL POR SOBRE INTERESES INDIVIDUALES?', 'EVALÚA COMPROMISO GRUPAL.', TRUE,  2,  1),
(5,  'ALINEACIÓN ESTRATÉGICA',     '¿COMUNICA CON CLARIDAD LA VISIÓN Y OBJETIVOS DEL PROYECTO AL EQUIPO?', 'EVALÚA VISIÓN Y DIRECCIÓN.', TRUE,  3,  2),
(6,  'SEGUIMIENTO DE METAS',       '¿VERIFICA PERIÓDICAMENTE EL AVANCE HACIA LOS HITOS DEFINIDOS?', 'EVALÚA CONTROL DE DIRECCIÓN.', TRUE,  3,  1),
(7,  'DELEGACIÓN EFECTIVA',        '¿ASIGNA TAREAS CONSIDERANDO LAS FORTALEZAS DE CADA INTEGRANTE?', 'EVALÚA DELEGACIÓN.', TRUE,  4,  3),
(8,  'AUTONOMÍA DEL EQUIPO',       '¿FOMENTA LA TOMA DE DECISIONES AUTÓNOMA CON ACOMPAÑAMIENTO?', 'EVALÚA EMPOWERMENT.', TRUE,  4,  1),
(9,  'ANÁLISIS CAUSA RAÍZ',        '¿IDENTIFICA LA CAUSA RAÍZ ANTES DE APLICAR UN PARCHE TEMPORAL?', 'EVALÚA DIAGNÓSTICO.', TRUE,  5,  1),
(10, 'REGISTRO DE INCIDENTES',     '¿CÓMO EVALÚA SU DOCUMENTACIÓN DE HALLAZGOS PARA EVITAR RECURRENCIAS?', 'EVALÚA TRAZABILIDAD.', TRUE,  5,  2),
(11, 'VALIDACIÓN DE SOLUCIONES',   '¿VERIFICA CON PRUEBAS QUE LA CORRECCIÓN RESUELVE EL INCIDENTE?', 'EVALÚA IMPLEMENTACIÓN.', TRUE,  6,  1),
(12, 'MEJORA PREVENTIVA',          '¿CÓMO CALIFICA SUS PROPUESTAS PREVENTIVAS TRAS RESOLVER UNA FALLA?', 'EVALÚA SOLUCIÓN SOSTENIBLE.', TRUE,  6,  2),
(13, 'EXPLICACIÓN TÉCNICA',        '¿CÓMO CALIFICA SU ADAPTACIÓN DEL LENGUAJE TÉCNICO A LA AUDIENCIA?', 'EVALÚA CLARIDAD EXPOSITIVA.', TRUE,  7,  2),
(14, 'DOCUMENTACIÓN CLARA',        '¿REDACTA ESPECIFICACIONES Y MENSAJES CONCISOS Y SIN AMBIGÜEDADES?', 'EVALÚA COMUNICACIÓN ESCRITA.', TRUE,  7,  1),
(15, 'ESCUCHA SIN INTERRUPCIONES', '¿CÓMO CALIFICA SU ESCUCHA ACTIVA ANTES DE PROPONER SOLUCIONES?', 'EVALÚA ESCUCHA ACTIVA.', TRUE,  8,  2),
(16, 'VALIDACIÓN DE COMPRENSIÓN',  '¿CONFIRMA QUE ENTENDIÓ CORRECTAMENTE LO SOLICITADO POR EL INTERLOCUTOR?', 'EVALÚA FEEDBACK.', TRUE,  8,  1),
(17, 'MATRIZ DE PRIORIDAD',        '¿ORDENA SUS TAREAS DIARIAS SEGÚN IMPACTO Y URGENCIA?', 'EVALÚA PRIORIZACIÓN.', TRUE,  9,  1),
(18, 'MANEJO DE IMPREVISTOS',      '¿CON QUÉ FRECUENCIA REORGANIZA PENDIENTES SIN PERDER ENTREGABLES CLAVE?', 'EVALÚA FOCO.', TRUE,  9,  3),
(19, 'CUMPLIMIENTO DE PLAZOS',     '¿CÓMO CALIFICA SU CUMPLIMIENTO DE LAS FECHAS COMPROMETIDAS?', 'EVALÚA ESTIMACIÓN Y PLAZOS.', TRUE,  10, 2),
(20, 'ALERTA TEMPRANA DE DESVÍOS', '¿AVISA CON ANTICIPACIÓN SI DETECTA RIESGO DE RETRASO?', 'EVALÚA GESTIÓN DE PLAZOS.', TRUE,  10, 1),
(21, 'CONTENCIÓN DE RECLAMOS',     '¿PRIORIZA LA CONTENCIÓN Y SOLUCIÓN ANTE UN RECLAMO CRÍTICO DE CLIENTE?', 'PREGUNTA ÚNICA DE FACTOR INCOMPLETO.', TRUE,  11, 1),
(22, 'PREGUNTA OBSOLETA PRUEBA',   '¿UTILIZA PLANILLAS MANUALES PARA EL SEGUIMIENTO DE TAREAS?', 'PREGUNTA INACTIVA PARA PROBAR FILTROS EN CU20.', FALSE, 1,  1)
ON CONFLICT DO NOTHING;

-- 6. PONDERACIONES POR PREGUNTA (suman 10.0 en cada pregunta)
INSERT INTO pregunta_opcion (id_pregunta, id_item_opcion, ponderacion) VALUES
-- Preguntas Verdadero / Falso (10.0 / 0.0)
(1,  1, 10.0), (1,  2, 0.0),
(4,  1, 10.0), (4,  2, 0.0),
(6,  1, 10.0), (6,  2, 0.0),
(8,  1, 10.0), (8,  2, 0.0),
(9,  1, 10.0), (9,  2, 0.0),
(11, 1, 10.0), (11, 2, 0.0),
(14, 1, 10.0), (14, 2, 0.0),
(16, 1, 10.0), (16, 2, 0.0),
(17, 1, 10.0), (17, 2, 0.0),
(20, 1, 10.0), (20, 2, 0.0),
(21, 1, 10.0), (21, 2, 0.0),
(22, 1, 10.0), (22, 2, 0.0),
-- Preguntas Escala de Valoración (0.0 / 1.0 / 3.0 / 6.0)
(2,  3, 0.0), (2,  4, 1.0), (2,  5, 3.0), (2,  6, 6.0),
(3,  3, 0.0), (3,  4, 1.0), (3,  5, 3.0), (3,  6, 6.0),
(5,  3, 0.0), (5,  4, 1.0), (5,  5, 3.0), (5,  6, 6.0),
(10, 3, 0.0), (10, 4, 1.0), (10, 5, 3.0), (10, 6, 6.0),
(12, 3, 0.0), (12, 4, 1.0), (12, 5, 3.0), (12, 6, 6.0),
(13, 3, 0.0), (13, 4, 1.0), (13, 5, 3.0), (13, 6, 6.0),
(15, 3, 0.0), (15, 4, 1.0), (15, 5, 3.0), (15, 6, 6.0),
(19, 3, 0.0), (19, 4, 1.0), (19, 5, 3.0), (19, 6, 6.0),
-- Preguntas Escala de Frecuencia (0.0 / 1.0 / 2.0 / 3.0 / 4.0)
(7,  7, 0.0), (7,  8, 1.0), (7,  9, 2.0), (7,  10, 3.0), (7,  11, 4.0),
(18, 7, 0.0), (18, 8, 1.0), (18, 9, 2.0), (18, 10, 3.0), (18, 11, 4.0)
ON CONFLICT DO NOTHING;

-- 7. PUESTOS Y COMPETENCIAS REQUERIDAS (6 puestos: activos con/sin evaluaciones, uno no evaluable y uno inactivo)
INSERT INTO puesto (id_puesto, codigo, nombre, descripcion, activo, id_empresa) VALUES
(1, 'PST-001', 'DESARROLLADOR BACKEND JAVA',   'DESARROLLO DE SERVICIOS Y APIS REST CON JAVA Y SPRING BOOT.', TRUE,  1),
(2, 'PST-002', 'DESARROLLADOR FRONTEND REACT', 'CONSTRUCCIÓN DE INTERFACES WEB CON REACT Y TYPESCRIPT.', TRUE,  2),
(3, 'PST-003', 'ANALISTA FUNCIONAL',           'RELEVAMIENTO DE REQUERIMIENTOS Y ESPECIFICACIÓN DE CASOS DE USO.', TRUE,  3),
(4, 'PST-004', 'TECH LEAD',                    'LIDERAZGO TÉCNICO DE CÉLULAS DE DESARROLLO MULTIDISCIPLINARIAS.', TRUE,  1),
(5, 'PST-005', 'SOPORTE TÉCNICO N2',           'RESOLUCIÓN DE INCIDENTES COMPLEJOS Y ATENCIÓN A CLIENTES.', TRUE,  4),
(6, 'PST-006', 'LÍDER DE CALIDAD',             'DEFINICIÓN DE ESTRATEGIA DE CALIDAD Y ASEGURAMIENTO.', FALSE, 2)
ON CONFLICT DO NOTHING;

-- Nota: PST-005 incluye CMP-006 (no evaluable) para probar el Flujo Alternativo 9.A de CU025
INSERT INTO puesto_competencia (id_competencia_requerida, id_puesto, id_competencia, puntaje_minimo) VALUES
(1,  1, 1, 5.0),
(2,  1, 3, 5.5),
(3,  2, 1, 5.0),
(4,  2, 4, 5.0),
(5,  3, 3, 5.0),
(6,  3, 4, 6.0),
(7,  4, 1, 6.0),
(8,  4, 2, 6.0),
(9,  4, 5, 5.5),
(10, 5, 3, 5.0),
(11, 5, 6, 5.0),
(12, 6, 5, 5.0)
ON CONFLICT DO NOTHING;

-- 8. CANDIDATOS (15: 1001..1009 con cuestionarios, 1010..1014 libres para CU025, 1015 eliminado)
INSERT INTO candidato (
    nro_candidato, apellido, nombre, nro_documento, tipo_documento,
    fecha_nacimiento, genero, nacionalidad, email, escolaridad, eliminado
) VALUES
(1001, 'GÓMEZ',      'JUAN',      '38100101', 'DNI', '1994-03-15', 'H', 'ARGENTINA', 'juan.gomez@capitalhumano.test',       'UNIVERSITARIO COMPLETO', FALSE),
(1002, 'RODRÍGUEZ',  'MARÍA',     '39200202', 'DNI', '1996-07-22', 'M', 'ARGENTINA', 'maria.rodriguez@capitalhumano.test',  'UNIVERSITARIO COMPLETO', FALSE),
(1003, 'FERNÁNDEZ',  'LUCAS',     '37300303', 'DNI', '1993-11-08', 'H', 'ARGENTINA', 'lucas.fernandez@capitalhumano.test',  'TERCIARIO COMPLETO',     FALSE),
(1004, 'LÓPEZ',      'SOFÍA',     '40400404', 'DNI', '1998-01-30', 'M', 'ARGENTINA', 'sofia.lopez@capitalhumano.test',      'UNIVERSITARIO EN CURSO', FALSE),
(1005, 'MARTÍNEZ',   'MATEO',     '36500505', 'LE',  '1991-09-12', 'H', 'ARGENTINA', 'mateo.martinez@capitalhumano.test',   'POSGRADO',               FALSE),
(1006, 'PÉREZ',      'VALENTINA', '41600606', 'DNI', '1999-05-19', 'M', 'ARGENTINA', 'valentina.perez@capitalhumano.test',  'UNIVERSITARIO COMPLETO', FALSE),
(1007, 'GARCÍA',     'NICOLÁS',   '39700707', 'DNI', '1995-12-03', 'H', 'ARGENTINA', 'nicolas.garcia@capitalhumano.test',   'UNIVERSITARIO EN CURSO', FALSE),
(1008, 'SÁNCHEZ',    'CAMILA',    '40800808', 'DNI', '1997-04-27', 'M', 'ARGENTINA', 'camila.sanchez@capitalhumano.test',   'UNIVERSITARIO COMPLETO', FALSE),
(1009, 'ROMERO',     'TOMÁS',     '38900909', 'LC',  '1994-08-14', 'H', 'ARGENTINA', 'tomas.romero@capitalhumano.test',     'TERCIARIO COMPLETO',     FALSE),
(1010, 'SOSA',       'MARTINA',   '42010101', 'DNI', '2000-02-11', 'M', 'ARGENTINA', 'martina.sosa@capitalhumano.test',     'UNIVERSITARIO EN CURSO', FALSE),
(1011, 'TORRES',     'SANTIAGO',  '39111213', 'DNI', '1996-06-25', 'H', 'ARGENTINA', 'santiago.torres@capitalhumano.test',  'UNIVERSITARIO COMPLETO', FALSE),
(1012, 'ÁLVAREZ',    'AGUSTINA',  '40121314', 'DNI', '1998-10-04', 'M', 'ARGENTINA', 'agustina.alvarez@capitalhumano.test', 'UNIVERSITARIO COMPLETO', FALSE),
(1013, 'RUIZ',       'FEDERICO',  '37131415', 'PP',  '1992-07-18', 'H', 'ARGENTINA', 'federico.ruiz@capitalhumano.test',    'POSGRADO',               FALSE),
(1014, 'DÍAZ',       'PAULA',     '41141516', 'DNI', '1999-09-29', 'M', 'ARGENTINA', 'paula.diaz@capitalhumano.test',       'UNIVERSITARIO EN CURSO', FALSE),
(1015, 'CASTRO',     'FACUNDO',   '35151617', 'DNI', '1990-01-10', 'H', 'ARGENTINA', 'facundo.castro@capitalhumano.test',   'TERCIARIO COMPLETO',     TRUE)
ON CONFLICT DO NOTHING;

-- 9. CUESTIONARIOS (9: cubren todos los estados y 2 lotes de fecha en PST-001)
-- Claves listas para probar CU026:
--   Candidato 1007 (DNI 39700707) -> clave 'CLAVE007' (ACTIVO, para iniciar de cero)
--   Candidato 1009 (LC  38900909) -> clave 'CLAVE009' (EN_PROCESO, para retomar bloque 2)
INSERT INTO cuestionario (
    id_cuestionario, estado, clave_ingreso, cant_accesos,
    fecha_creacion, fecha_inicio, fecha_fin, fecha_ultimo_ingreso,
    nro_candidato, id_puesto
) VALUES
-- PST-001 Lote 1 (2026-10-05)
(1, 'COMPLETO',      'CLAVE001', 1, '2026-10-05 09:00:00', '2026-10-05 10:00:00', '2026-10-05 10:25:00', '2026-10-05 10:20:00', 1001, 1),
(2, 'COMPLETO',      'CLAVE002', 2, '2026-10-05 09:00:00', '2026-10-05 11:00:00', '2026-10-05 11:32:00', '2026-10-05 11:28:00', 1002, 1),
(3, 'COMPLETO',      'CLAVE003', 1, '2026-10-05 09:00:00', '2026-10-05 14:00:00', '2026-10-05 14:18:00', '2026-10-05 14:15:00', 1003, 1),
(4, 'INCOMPLETO',    'CLAVE004', 2, '2026-10-05 09:00:00', '2026-10-05 15:00:00', '2026-10-07 09:00:00', '2026-10-05 15:20:00', 1004, 1),
(5, 'SIN_CONTESTAR', 'CLAVE005', 0, '2026-10-05 09:00:00', NULL,                  '2026-10-08 09:00:00', NULL,                  1005, 1),
-- PST-001 Lote 2 (2026-10-12)
(6, 'COMPLETO',      'CLAVE006', 1, '2026-10-12 10:00:00', '2026-10-12 11:00:00', '2026-10-12 11:22:00', '2026-10-12 11:18:00', 1006, 1),
(7, 'ACTIVO',        'CLAVE007', 0, '2026-10-12 10:00:00', NULL,                  NULL,                  NULL,                  1007, 1),
-- PST-002 Lote 1 (2026-10-08)
(8, 'COMPLETO',      'CLAVE008', 1, '2026-10-08 14:00:00', '2026-10-08 15:00:00', '2026-10-08 15:20:00', '2026-10-08 15:18:00', 1008, 2),
(9, 'EN_PROCESO',    'CLAVE009', 1, '2026-10-08 14:00:00', '2026-10-08 16:00:00', NULL,                  '2026-10-08 16:10:00', 1009, 2)
ON CONFLICT DO NOTHING;

-- 10. BLOQUES DE CUESTIONARIO (2 bloques de 4 preguntas para cada cuestionario iniciado)
INSERT INTO bloque_cuestionario (id_bloque, nro_bloque, completado, id_cuestionario) VALUES
-- Cuestionario 1 (COMPLETO)
(1,  1, TRUE,  1),
(2,  2, TRUE,  1),
-- Cuestionario 2 (COMPLETO)
(3,  1, TRUE,  2),
(4,  2, TRUE,  2),
-- Cuestionario 3 (COMPLETO)
(5,  1, TRUE,  3),
(6,  2, TRUE,  3),
-- Cuestionario 4 (INCOMPLETO: solo completó el bloque 1)
(7,  1, TRUE,  4),
(8,  2, FALSE, 4),
-- Cuestionario 6 (COMPLETO)
(9,  1, TRUE,  6),
(10, 2, TRUE,  6),
-- Cuestionario 8 (COMPLETO)
(11, 1, TRUE,  8),
(12, 2, TRUE,  8),
-- Cuestionario 9 (EN_PROCESO: bloque 1 completado, bloque 2 pendiente para CU026)
(13, 1, TRUE,  9),
(14, 2, FALSE, 9)
ON CONFLICT DO NOTHING;

-- 11. RESPUESTAS DE CANDIDATOS (8 preguntas por cuestionario, consistentes con los resultados)
INSERT INTO respuesta_candidato (id_respuesta, fecha_hora_respuesta, orden_pregunta, id_bloque, id_pregunta, id_item_opcion) VALUES
-- Cuestionario 1 (Cand 1001, PST-001 - puntaje alto: 8.0 en CMP-001 y 8.0 en CMP-003)
(1,  '2026-10-05 10:02:00', 1, 1,  1,  1),
(2,  '2026-10-05 10:04:00', 2, 1,  2,  6),
(3,  '2026-10-05 10:06:00', 3, 1,  3,  6),
(4,  '2026-10-05 10:08:00', 4, 1,  4,  1),
(5,  '2026-10-05 10:12:00', 1, 2,  9,  1),
(6,  '2026-10-05 10:15:00', 2, 2,  10, 6),
(7,  '2026-10-05 10:18:00', 3, 2,  11, 1),
(8,  '2026-10-05 10:22:00', 4, 2,  12, 6),

-- Cuestionario 2 (Cand 1002, PST-001 - puntaje medio-alto: 6.5 en CMP-001 y 8.0 en CMP-003)
(9,  '2026-10-05 11:03:00', 1, 3,  1,  1),
(10, '2026-10-05 11:06:00', 2, 3,  2,  5),
(11, '2026-10-05 11:10:00', 3, 3,  3,  5),
(12, '2026-10-05 11:14:00', 4, 3,  4,  1),
(13, '2026-10-05 11:18:00', 1, 4,  9,  1),
(14, '2026-10-05 11:22:00', 2, 4,  10, 6),
(15, '2026-10-05 11:26:00', 3, 4,  11, 1),
(16, '2026-10-05 11:30:00', 4, 4,  12, 6),

-- Cuestionario 3 (Cand 1003, PST-001 - puntaje bajo: 1.0 en CMP-001 y 0.5 en CMP-003 -> NO cumple mínimos)
(17, '2026-10-05 14:02:00', 1, 5,  1,  2),
(18, '2026-10-05 14:04:00', 2, 5,  2,  4),
(19, '2026-10-05 14:06:00', 3, 5,  3,  5),
(20, '2026-10-05 14:08:00', 4, 5,  4,  2),
(21, '2026-10-05 14:10:00', 1, 6,  9,  2),
(22, '2026-10-05 14:12:00', 2, 6,  10, 4),
(23, '2026-10-05 14:14:00', 3, 6,  11, 2),
(24, '2026-10-05 14:16:00', 4, 6,  12, 4),

-- Cuestionario 4 (Cand 1004, PST-001 - INCOMPLETO: bloque 1 respondido, bloque 2 sin responder)
(25, '2026-10-05 15:04:00', 1, 7,  1,  1),
(26, '2026-10-05 15:08:00', 2, 7,  2,  5),
(27, '2026-10-05 15:12:00', 3, 7,  3,  6),
(28, '2026-10-05 15:16:00', 4, 7,  4,  1),
(29, NULL,                  1, 8,  9,  NULL),
(30, NULL,                  2, 8,  10, NULL),
(31, NULL,                  3, 8,  11, NULL),
(32, NULL,                  4, 8,  12, NULL),

-- Cuestionario 6 (Cand 1006, PST-001 Lote 2 - 8.0 en CMP-001 y 6.5 en CMP-003 -> cumple mínimos)
(33, '2026-10-12 11:02:00', 1, 9,  1,  1),
(34, '2026-10-12 11:05:00', 2, 9,  2,  6),
(35, '2026-10-12 11:08:00', 3, 9,  3,  6),
(36, '2026-10-12 11:10:00', 4, 9,  4,  1),
(37, '2026-10-12 11:13:00', 1, 10, 9,  1),
(38, '2026-10-12 11:16:00', 2, 10, 10, 5),
(39, '2026-10-12 11:18:00', 3, 10, 11, 1),
(40, '2026-10-12 11:20:00', 4, 10, 12, 5),

-- Cuestionario 8 (Cand 1008, PST-002 - 8.0 en CMP-001 y 8.0 en CMP-004 -> cumple mínimos)
(41, '2026-10-08 15:02:00', 1, 11, 1,  1),
(42, '2026-10-08 15:04:00', 2, 11, 2,  6),
(43, '2026-10-08 15:06:00', 3, 11, 3,  6),
(44, '2026-10-08 15:08:00', 4, 11, 4,  1),
(45, '2026-10-08 15:11:00', 1, 12, 13, 6),
(46, '2026-10-08 15:14:00', 2, 12, 14, 1),
(47, '2026-10-08 15:16:00', 3, 12, 15, 6),
(48, '2026-10-08 15:18:00', 4, 12, 16, 1),

-- Cuestionario 9 (Cand 1009, PST-002 - EN_PROCESO: bloque 1 respondido, bloque 2 pendiente)
(49, '2026-10-08 16:02:00', 1, 13, 1,  1),
(50, '2026-10-08 16:04:00', 2, 13, 2,  6),
(51, '2026-10-08 16:06:00', 3, 13, 3,  5),
(52, '2026-10-08 16:08:00', 4, 13, 4,  1),
(53, NULL,                  1, 14, 13, NULL),
(54, NULL,                  2, 14, 14, NULL),
(55, NULL,                  3, 14, 15, NULL),
(56, NULL,                  4, 14, 16, NULL)
ON CONFLICT DO NOTHING;

-- 12. RESULTADOS Y RESULTADOS POR COMPETENCIA (para los 5 cuestionarios COMPLETO)
INSERT INTO resultado (id_resultado, fecha_calculo, id_cuestionario) VALUES
(1, '2026-10-05 10:25:00', 1),
(2, '2026-10-05 11:32:00', 2),
(3, '2026-10-05 14:18:00', 3),
(4, '2026-10-12 11:22:00', 6),
(5, '2026-10-08 15:20:00', 8)
ON CONFLICT DO NOTHING;

INSERT INTO resultado_competencia (id_res_comp, puntaje_obtenido, puntaje_requerido, id_resultado, id_competencia) VALUES
-- Resultado 1 (Cand 1001, PST-001 -> cumple mínimos, total 16.0)
(1,  8.0, 5.0, 1, 1),
(2,  8.0, 5.5, 1, 3),
-- Resultado 2 (Cand 1002, PST-001 -> cumple mínimos, total 14.5)
(3,  6.5, 5.0, 2, 1),
(4,  8.0, 5.5, 2, 3),
-- Resultado 3 (Cand 1003, PST-001 -> NO cumple mínimos, total 1.5)
(5,  1.0, 5.0, 3, 1),
(6,  0.5, 5.5, 3, 3),
-- Resultado 4 (Cand 1006, PST-001 Lote 2 -> cumple mínimos, total 14.5)
(7,  8.0, 5.0, 4, 1),
(8,  6.5, 5.5, 4, 3),
-- Resultado 5 (Cand 1008, PST-002 -> cumple mínimos, total 16.0)
(9,  8.0, 5.0, 5, 1),
(10, 8.0, 5.0, 5, 4)
ON CONFLICT DO NOTHING;

-- 13. CONSULTORES (CU01)
INSERT INTO consultor (id_consultor, usuario, contrasena, activo) VALUES
(1, 'CONSULTOR', 'consultor123', TRUE),
(2, 'JPEREZ',    'jperez123',    TRUE)
ON CONFLICT DO NOTHING;

-- 14. SINCRONIZAR SECUENCIAS DE POSTGRESQL (para que los próximos INSERT automáticos no choquen)
SELECT setval('empresa_id_empresa_seq', (SELECT COALESCE(MAX(id_empresa), 1) FROM empresa));
SELECT setval('puesto_id_puesto_seq', (SELECT COALESCE(MAX(id_puesto), 1) FROM puesto));
SELECT setval('competencia_id_competencia_seq', (SELECT COALESCE(MAX(id_competencia), 1) FROM competencia));
SELECT setval('puesto_competencia_id_competencia_requerida_seq', (SELECT COALESCE(MAX(id_competencia_requerida), 1) FROM puesto_competencia));
SELECT setval('factor_id_factor_seq', (SELECT COALESCE(MAX(id_factor), 1) FROM factor));
SELECT setval('opcion_respuesta_id_opcion_resp_seq', (SELECT COALESCE(MAX(id_opcion_resp), 1) FROM opcion_respuesta));
SELECT setval('item_opcion_id_item_opcion_seq', (SELECT COALESCE(MAX(id_item_opcion), 1) FROM item_opcion));
SELECT setval('pregunta_id_pregunta_seq', (SELECT COALESCE(MAX(id_pregunta), 1) FROM pregunta));
SELECT setval('pregunta_opcion_id_pregunta_opcion_seq', (SELECT COALESCE(MAX(id_pregunta_opcion), 1) FROM pregunta_opcion));
SELECT setval('cuestionario_id_cuestionario_seq', (SELECT COALESCE(MAX(id_cuestionario), 1) FROM cuestionario));
SELECT setval('bloque_cuestionario_id_bloque_seq', (SELECT COALESCE(MAX(id_bloque), 1) FROM bloque_cuestionario));
SELECT setval('respuesta_candidato_id_respuesta_seq', (SELECT COALESCE(MAX(id_respuesta), 1) FROM respuesta_candidato));
SELECT setval('resultado_id_resultado_seq', (SELECT COALESCE(MAX(id_resultado), 1) FROM resultado));
SELECT setval('resultado_competencia_id_res_comp_seq', (SELECT COALESCE(MAX(id_res_comp), 1) FROM resultado_competencia));
SELECT setval('consultor_id_consultor_seq', (SELECT COALESCE(MAX(id_consultor), 1) FROM consultor));

COMMIT;
