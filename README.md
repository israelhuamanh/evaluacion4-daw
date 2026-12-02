# Evaluación N.º 04 — Microservicios: Mantenimiento de Equipos

**Tecsup · Desarrollo de Aplicaciones Web · Estudiante:** Huaman Huaman Israel Angel (Fila N.º 8)

Sistema de microservicios Spring Boot 3.5 / Spring Cloud 2025 para controlar **clientes, equipos y órdenes de servicio**, con:

- **Eureka Server** (descubrimiento) y **Spring Cloud Gateway** (punto de entrada único)
- **OpenFeign** para la comunicación entre microservicios
- **Resilience4j** (Circuit Breaker + Fallback) para tolerancia a fallos
- **Spring Boot Actuator + Micrometer Prometheus** (métricas), **Prometheus** y **Grafana** (dashboard)
- **MySQL** con una base de datos por servicio
- **Panel administrativo React** desplegado en **Vercel**; backend desplegado en **Railway**

## URLs en producción

| Componente | URL |
|---|---|
| Panel React (Vercel) | https://evaluacion4-daw.vercel.app |
| API Gateway (Railway) | https://api-gateway-production-f851f522.up.railway.app |
| Eureka Dashboard | https://eureka-server-production-6ccd1843.up.railway.app |
| Grafana (+ Prometheus interno) | https://grafana-prometheus-production.up.railway.app |

## Arquitectura

```mermaid
flowchart TD
    React["Panel React (Vercel)"] --> GW["api-gateway :8080"]
    Postman --> GW
    GW -->|lb://| C["cliente-service :8081"]
    GW -->|lb://| E["equipo-service :8082"]
    GW -->|lb://| O["orden-servicio-service :8083"]
    E -->|"OpenFeign + CircuitBreaker"| C
    O -->|"OpenFeign + CircuitBreaker"| E
    C & E & O & GW -.registro.-> EU["eureka-server :8761"]
    C --> DB1[("bd_cliente")]
    E --> DB2[("bd_equipo")]
    O --> DB3[("bd_orden_servicio")]
    P["Prometheus"] -->|/actuator/prometheus| GW & C & E & O & EU
    G["Grafana"] --> P
```

## Estructura

```
eureka-server/  api-gateway/  cliente-service/  equipo-service/  orden-servicio-service/
frontend-react/  monitoring/{prometheus,grafana}/  database/  postman/  docker-compose.yml
```

## Ejecución local

```bash
# Opción A: todo con Docker
docker compose up --build

# Opción B: manual (MySQL en :3306, usuario root sin clave)
mysql -u root < database/01_create_databases.sql
cd eureka-server && mvn spring-boot:run      # luego cliente, equipo, orden y api-gateway
cd frontend-react && npm install && npm run dev
```

## Endpoints principales (vía Gateway)

| Método | Ruta | Descripción |
|---|---|---|
| GET/POST | `/api/clientes` | CRUD clientes |
| GET/POST | `/api/equipos` | CRUD equipos (valida cliente con OpenFeign) |
| GET | `/api/equipos/{id}/detalle` | Equipo + cliente (OpenFeign) |
| GET/POST | `/api/ordenes` | CRUD órdenes (valida equipo con OpenFeign) |
| GET | `/api/ordenes/{id}/detalle` | Orden + equipo (OpenFeign / Fallback) |
| PUT | `/api/ordenes/{id}/estado` | RECIBIDO, EN_REPARACION, LISTO, ENTREGADO |
| GET | `/actuator/health`, `/actuator/prometheus` | Actuator del Gateway |
| GET | `/monitor/{clientes,equipos,ordenes}/{health,prometheus,circuitbreakers}` | Actuator de cada servicio vía Gateway |

## Prueba de tolerancia a fallos

1. Detener `equipo-service`.
2. `GET /api/ordenes/1/detalle` → responde **200** con `fallbackActivo: true` y equipo `EQ-FALLBACK-1`.
3. `GET /monitor/ordenes/circuitbreakers` → `equipoServiceCB` en estado **OPEN**.
4. En Grafana se observa el cambio de estado del Circuit Breaker.

La colección Postman está en `postman/Mantenimiento_Equipos.postman_collection.json`.
Informe completo: [`INFORME_EVALUACION_04.pdf`](INFORME_EVALUACION_04.pdf).
