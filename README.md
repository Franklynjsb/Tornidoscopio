# Capit@l Humano — Gestión de Evaluaciones de Perfiles (Tornidoscopio)

Trabajo Práctico Integrador de las cátedras **Desarrollo de Software** y **Diseño de Sistemas de Información** (UTN FRSF - 2026).

> **Nota:** La aplicación ya se encuentra desplegada en **Vercel** (frontend) y **Render** (backend), conectada a nuestra base de datos PostgreSQL y a la API de Google Gemini. Esta guía documenta cómo ejecutar el proyecto, cargar el seed, correr las pruebas y consultar los endpoints en un entorno **local**.

---

## 1. Requisitos del Entorno

- **Java 21 (JDK 21)** *(el proyecto usa Java 21 y Spring Boot 3.4.3)*.
- **Maven** *(o ejecutarlo directamente desde IntelliJ IDEA)*.
- **PostgreSQL 16**.
- **Node.js 20+**.

---

## 2. Estructura del Repositorio

```text
Tornidoscopio-main/
├── api/                        # Backend en Spring Boot (Java 21)
│   ├── src/main/java/com/tornidoscopio/tp/
│   │   ├── config/             # Configuración de Spring Security y CORS
│   │   ├── controlador/        # Controladores REST (@RestController)
│   │   ├── dao/                # Interfaces e implementaciones del Patrón DAO
│   │   ├── dominio/            # Entidades de dominio (@Entity) y Enums
│   │   ├── dto/                # Objetos de Transferencia de Datos (DTOs)
│   │   ├── excepciones/        # Excepciones de negocio y manejo global (@RestControllerAdvice)
│   │   ├── servicio/           # Lógica de negocio (Gestores, Importador, Adaptadores)
│   │   └── TpApplication.java  # Clase principal de Spring Boot
│   └── src/main/resources/
│       ├── application.properties
│       ├── esquema_capital.sql # Script DDL de creación de tablas
│       └── seed_capital.sql    # Script DML con datos iniciales de prueba
├── docs/                       # Diagramas del sistema en PDF (DER, Clases, Secuencia)
└── frontend/                   # Aplicación Web en Next.js
```

---

## 3. Cómo Ejecutar el Proyecto Localmente

### Paso 1: Base de Datos y Carga del Seed (PostgreSQL)

1. Crear la base de datos local `capital_humano`:
   ```bash
   psql -U postgres -c "CREATE DATABASE capital_humano;"
   ```
2. Ejecutar el script de esquema y el archivo de seed en orden desde la raíz del repositorio:
   ```bash
   psql -U postgres -d capital_humano -f api/src/main/resources/esquema_capital.sql
   psql -U postgres -d capital_humano -f api/src/main/resources/seed_capital.sql
   ```

**Credenciales iniciales cargadas por `seed_capital.sql`:**
- **Consultores (CU 01):** `CONSULTOR / consultor123` y `JPEREZ / jperez123`
- **Candidatos con cuestionario disponible (CU 01 / CU 26):**
  - `DNI 39700707` — Clave `CLAVE007` *(estado `ACTIVO`)*
  - `LC 38900909` — Clave `CLAVE009` *(estado `EN_PROCESO`)*

---

### Paso 2: Levantar el Backend (API REST - Puerto `8080`)

Configurar las variables de entorno de conexión a PostgreSQL:
- `DB_URL=jdbc:postgresql://localhost:5432/capital_humano`
- `DB_USER=postgres`
- `DB_PASSWORD=<tu_contraseña>`
- `GEMINI_API_KEY=<tu_api_key>` *(opcional en local, solo necesaria para habilitar el CU 33 — Generar pregunta con IA)*

**Ejecución desde consola (con Maven):**
```bash
cd api
mvn spring-boot:run
```

**Ejecución desde IntelliJ IDEA:**
1. Configurar las variables de entorno en *Run → Edit Configurations → `TpApplication` → Environment variables*.
2. Ejecutar la clase principal `com.tornidoscopio.tp.TpApplication`.

**Documentación Swagger / OpenAPI:**
Una vez levantado el backend, los endpoints pueden probarse en `http://localhost:8080/swagger-ui/index.html`.

---

### Paso 3: Levantar el Frontend (Next.js - Puerto `3000`)

El frontend consume por defecto `http://localhost:8080/api` (configurable con `NEXT_PUBLIC_API_URL`).

```bash
cd frontend
npm install
npm run dev
```

Abrir en el navegador: `http://localhost:3000`.

---

## 4. Endpoints REST por Caso de Uso

| Código | Caso de Uso | Gestor / Servicio | Endpoints |
| :--- | :--- | :--- | :--- |
| **CU 01** | Autenticar usuario (Consultor y Candidato) | `GestorAutenticacion` + `AutenticadorLDAP` | `POST /api/auth/consultor`<br>`POST /api/auth/candidato` |
| **CU 06** | Importar candidatos (CSV) | `ImportadorCandidatos` | `POST /api/candidatos/importar` *(multipart/form-data, campo `file`)* |
| **CU 09** | Dar de alta puesto | `GestorPuestos` | `GET /api/empresas`<br>`GET /api/competencias`<br>`GET /api/puestos`<br>`POST /api/puestos` |
| **CU 13** | Dar de alta competencia | `GestorCompetencias` | `GET /api/competencias`<br>`POST /api/competencias` |
| **CU 17** | Dar de alta factor | `GestorFactores` | `GET /api/competencias`<br>`GET /api/factores`<br>`POST /api/factores` |
| **CU 20** | Gestionar preguntas | `GestorPreguntas` | `GET /api/competencias`<br>`GET /api/competencias/{idCompetencia}/factores`<br>`GET /api/preguntas` |
| **CU 21** | Dar de alta pregunta | `GestorPreguntas` | `GET /api/competencias`<br>`GET /api/competencias/{idCompetencia}/factores`<br>`GET /api/opciones-respuesta`<br>`POST /api/preguntas` |
| **CU 22** | Modificar pregunta | `GestorPreguntas` + `AuditorLog` | `GET /api/preguntas/{id}`<br>`PUT /api/preguntas/{id}` |
| **CU 23** | Dar de baja pregunta | `GestorPreguntas` + `AuditorLog` | `DELETE /api/preguntas/{id}` |
| **CU 24** | Gestionar opciones de respuestas | `GestorOpcionesRespuesta` | `GET /api/opciones-respuesta` |
| **CU 29** | Dar de alta opción de respuesta | `GestorOpcionesRespuesta` | `POST /api/opciones-respuesta` |
| **CU 25** | Evaluar candidatos | `GestorEvaluacion` + `GestorPuestos` | `GET /api/evaluaciones/candidatos`<br>`GET /api/puestos`<br>`GET /api/puestos/{idPuesto}/competencias-requeridas`<br>`POST /api/evaluaciones/validar-activos`<br>`POST /api/evaluaciones/generar`<br>`POST /api/evaluaciones/confirmar`<br>`POST /api/evaluaciones/exportar` |
| **CU 26** | Completar cuestionario | `GestorCompletarCuestionario` | `POST /api/cuestionarios/iniciar`<br>`GET /api/cuestionarios/instrucciones`<br>`POST /api/cuestionarios/{idCuestionario}/siguiente-bloque`<br>`POST /api/cuestionarios/{idCuestionario}/respuestas`<br>`POST /api/cuestionarios/{idCuestionario}/finalizar` |
| **CU 28** | Emitir orden de mérito | `GestorReportes` + `GestorPuestos` | `GET /api/puestos`<br>`GET /api/reportes/puestos/{idPuesto}/fechas`<br>`POST /api/reportes/puestos/{idPuesto}/orden-merito` |
| **CU 33** | Generar pregunta con IA *(Opcional)* | `GestorPreguntas` + `GeneradorPreguntasIA` | `POST /api/preguntas/generar-ia` |
| **Panel** | Métricas del Dashboard | `DashboardController` | `GET /api/dashboard/resumen` |

---

## 5. Cómo Correr las Pruebas

El backend cuenta con **pruebas unitarias** (JUnit 5 + Mockito, sin necesidad de base de datos) y **pruebas de integración** contra PostgreSQL (`@SpringBootTest` + `@Transactional` con rollback automático).

### Desde consola (Maven)

- **Ejecutar solo las pruebas unitarias** *(no requieren base de datos)*:
  ```bash
  cd api
  mvn test -Dtest="!*IntegracionTest,!TpApplicationTests"
  ```
- **Ejecutar todas las pruebas** *(unitarias + integración, con `DB_URL`, `DB_USER` y `DB_PASSWORD` configuradas)*:
  ```bash
  cd api
  mvn test
  ```
- **Ejecutar una suite puntual** *(ejemplo)*:
  ```bash
  cd api
  mvn test -Dtest=GestorPreguntasTest
  ```

### Desde IntelliJ IDEA
Click derecho sobre `api/src/test/java` (o sobre una clase de test puntual) → **Run 'All Tests'**.

### Suites incluidas

- **Pruebas Unitarias:**
  - `GestorAutenticacionTest` y `AutenticadorLDAPTest` (CU 01)
  - `ImportadorCandidatosTest` (CU 06)
  - `GestorPuestosTest` (CU 09 y CU 25)
  - `GestorCompetenciasTest`, `GestorFactoresTest` y `CompetenciaFactorControllerTest` (CU 13 y CU 17)
  - `GestorPreguntasTest` (CU 20, CU 21, CU 22 y CU 23)
  - `GestorOpcionesRespuestaTest` (CU 24 y CU 29)
  - `GestorEvaluacionTest` (CU 25)
  - `GestorCompletarCuestionarioTest`, `CuestionarioDomainTest` y `FactorTest` (CU 26)
  - `GestorReportesTest` (CU 28)

- **Pruebas de Integración** *(se activan automáticamente cuando `DB_URL` está configurada)*:
  - `CU013yCU017IntegracionTest`
  - `CU020yCU021IntegracionTest`
  - `CU025IntegracionTest`
  - `CU026IntegracionTest`
  - `CU028IntegracionTest`

---

## 6. Patrones de Diseño Aplicados

Además de la arquitectura en capas (`controlador` → `servicio` → `dao` → `dominio`), el sistema implementa los siguientes patrones de diseño:

| Patrón | Tipo | Dónde se aplica |
| :--- | :--- | :--- |
| **DAO (+ DTO)** | Persistencia / Transferencia | Interfaces `I*DAO` e implementaciones JPA `*DAOImpl` en `dao/`, junto con los DTOs en `dto/` para desacoplar el acceso a datos y la API REST de las entidades de dominio. |
| **Builder** | Creacional | Construcción paso a paso de entidades complejas (`Candidato`, `Cuestionario`, `Pregunta`, `Resultado`, etc.) y DTOs mediante `@Builder`, y configuración de `RestClient.builder()`. |
| **Singleton** | Creacional | Gestionado por el contenedor de Spring Boot (`@Service`, `@Repository`, `@Component`, `@RestController`), garantizando una única instancia compartida por cada Gestor, DAO y Controlador. |
| **Strategy** | Comportamiento | Interfaces inyectadas con Spring que permiten intercambiar implementaciones sin modificar los gestores: `IAuditor` (`AuditorLog`), `IServicioAutenticacion` (`AutenticadorLDAP`) e `IServicioIA` (`GeneradorPreguntasIA`). |
| **Adapter** | Estructural | `GeneradorPreguntasIA` adapta la API externa de Google Gemini a la interfaz de dominio `IServicioIA` (CU 33). |
