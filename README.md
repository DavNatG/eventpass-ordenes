# EventPass — MS Órdenes

Compra de entradas con **aceptación inmediata**. Es el **productor** de la cola Amazon SQS `eventpass-ordenes-creadas`: la emisión de tickets la hace de forma asíncrona la función Lambda `eventpass-emitir-tickets`.

Parte de la plataforma **EventPass** (EP3). La arquitectura completa, el cluster
Docker Swarm y la puesta en marcha están en el repositorio **`eventpass-infra`**.

## Endpoints

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| GET | `/` | Índice de endpoints | 200 |
| GET | `/api/ordenes` | Lista órdenes | 200 |
| GET | `/api/ordenes/{id}` | Detalle con sus tickets (consulta al MS Tickets) | 200 / 404 |
| POST | `/api/ordenes` | Compra `{usuarioId, eventoId, cantidad}` | 201 / 400 / 404 / 409 / 503 |
| POST | `/api/ordenes/{id}/confirmar` | Marca `TICKETS_EMITIDOS` (lo llama la **Lambda**) | 200 / 409 |
| DELETE | `/api/ordenes/{id}` | Anula: devuelve aforo y anula tickets | 204 |

Todas las respuestas incluyen la cabecera `X-Servido-Por` con el id del contenedor que
respondió (útil para ver el balanceo entre réplicas de Swarm). Los errores usan el
formato común `ApiError`: `{status, message, path, fieldErrors, timestamp}`.

## Flujo de compra (saga con compensación)

```
POST /api/ordenes
 ├─ 1. GET  auth    /api/usuarios/{id}               404 si no existe
 ├─ 2. POST eventos /api/eventos/{id}/aforo/descontar 409 si no queda aforo
 ├─ 3. guarda la orden: ACEPTADA                      -> responde 201 de inmediato
 └─ 4. publica OrdenCreada en SQS
        └─ si falla: devuelve el aforo, orden ANULADA, responde 503

SQS -> Lambda -> POST tickets /api/tickets/emitir -> POST /api/ordenes/{id}/confirmar
                                                     estado: TICKETS_EMITIDOS
```

Mensaje publicado en la cola:

```json
{ "ordenId": 7, "eventoId": 1, "eventoNombre": "Festival Andes Sound", "cantidad": 2 }
```

**Modo local:** si `SQS_QUEUE_URL` está vacía se usa `DirectoPublicadorOrdenes`, que llama
directo al MS Tickets (sin AWS). En la nube se activa `SqsPublicadorOrdenes`. Las
credenciales de AWS **no** van en la imagen: el SDK las toma del rol de la instancia
EC2 (rol creado por la plantilla de infra, o `LabInstanceProfile` en Learner Lab) mediante IMDSv2.

## Ejecutar

**Con Maven (H2 en memoria, sin Docker):**

```bash
mvn spring-boot:run          # http://localhost:8083
mvn verify                   # pruebas (JUnit 5 + MockMvc)
```

**Con Docker:**

```bash
docker build -t eventpass-ordenes .
docker run --rm -p 8083:8080 eventpass-ordenes          # H2 en memoria
curl http://localhost:8083/actuator/health
```

Para levantar los 4 microservicios juntos con PostgreSQL usa
`eventpass-infra/swarm/docker-compose.yml`.

### Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `SERVER_PORT` | `8083` (`8080` en la imagen) | Puerto HTTP |
| `SPRING_DATASOURCE_URL` | H2 en memoria | En Docker/Swarm: `jdbc:postgresql://postgres:5432/ordenes_db` |
| `SPRING_DATASOURCE_USERNAME` | `sa` | Usuario de la BD |
| `/run/secrets/spring.datasource.password` | — | Contraseña de la BD como **Docker secret** (nunca en el repo) |
| `AUTH_URL`, `EVENTOS_URL`, `TICKETS_URL` | `http://localhost:808x` | URL de los otros microservicios (en Swarm: `http://auth:8080`, etc.) |
| `SQS_QUEUE_URL` | vacía | URL de la cola; vacía = modo local |
| `AWS_REGION` | `us-east-2` | Región de SQS |

## Dockerfile

Build **multi-etapa** optimizado:

1. **build** — `maven:3.9-eclipse-temurin-21-alpine`. Copia primero solo el `pom.xml` y descarga
   dependencias: esa capa se reutiliza mientras no cambien. Usa caché de BuildKit para `~/.m2`.
2. **layers** — extrae el `.jar` en capas (`dependencies`, `spring-boot-loader`, `application`), así un
   cambio de código solo reconstruye la última capa (pocos KB) y no las librerías (~60 MB).
3. **runtime** — solo `eclipse-temurin:21-jre-alpine` (sin JDK ni Maven):
   - usuario **sin privilegios** `eventpass` (no corre como root)
   - `HEALTHCHECK` contra `/actuator/health/liveness` (Docker y Swarm detectan réplicas caídas)
   - JVM adaptada al contenedor: `-XX:MaxRAMPercentage=75`, `ExitOnOutOfMemoryError`
   - apagado ordenado (`server.shutdown=graceful`) para *rolling updates* sin cortar peticiones
   - etiquetas OCI con versión, commit y repositorio de origen

`.dockerignore` deja fuera `target/`, `.git/` y archivos del IDE.

## CI/CD (`.github/workflows/ci-cd.yml`)

| Etapa | Ramas | Qué hace |
|---|---|---|
| **build-test** | todas + PR | `mvn verify`, publica el reporte de pruebas |
| **imagen** | `develop`, `main` | build con Buildx (caché GHA) y push a Docker Hub: `sha-<commit>` + `latest`/`develop` |
| **deploy** | `main` | `docker service update` en el manager de Swarm (rolling update con rollback automático) y prueba de humo a través del API Gateway |

Cada imagen queda etiquetada con el SHA del commit: se puede saber exactamente qué
código corre en producción y volver atrás con `docker service rollback eventpass_ordenes`.

**Secretos:** `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN` y, en el ambiente `aws-academy`,
`SSH_PRIVATE_KEY`, `SWARM_MANAGER_HOST`, `API_URL`, `API_KEY` (ver `eventpass-infra`).
