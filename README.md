# eventoitch-gateway

API Gateway de EventoITCH con Spring Cloud Gateway (WebFlux). Es la única URL que usa el frontend:
enruta `/api/v1/<recurso>/**` a cada microservicio registrado en Eureka. Decisión y tabla de rutas
completa: `eventoitch-docs/decisiones/ADR-0004-api-gateway.md`.

## Rutas

| Ruta pública | Servicio en Eureka | Ruta en el servicio |
|---|---|---|
| `/api/v1/auth/**` | `ms-autenticacion` | igual |
| `/api/v1/usuarios/**` | `ms-usuarios` | igual |
| `/api/v1/codigos-qr/**` | `ms-qr` | igual |
| `/api/v1/consultas-clima/**` | `ms-clima` | igual |
| `/api/v1/agendas/**` | `ms-agenda` | `/api/agenda/**` |
| `/api/v1/inscripciones/**` | `inscripciones` | `/api/inscripciones/**` |
| `/api/v1/eventos/**` | `ms-eventos` | `/api/evento/**` |

`/api/v1/interno/**` no se enruta (404). El gateway no valida el JWT: reenvía `Authorization` y las
cookies, y cada servicio valida el token.

## Ejecutar en local

```bash
cp .env.example .env   # y llenar las credenciales de Eureka
./mvnw spring-boot:run
curl http://localhost:8080/actuator/health
```

## Variables de entorno

| Variable | Uso | Por defecto |
|---|---|---|
| `PORT` | Puerto (Railway lo asigna) | `8080` |
| `EUREKA_ENABLED` | Consultar el registro de Eureka | `true` |
| `EUREKA_ESQUEMA`, `EUREKA_HOST` | Dirección del Eureka Server | `http`, `localhost:8761` |
| `EUREKA_USER`, `EUREKA_PASSWORD` | Credenciales del Eureka Server | |
| `FRONTEND_ORIGIN` | Origen permitido por CORS | `http://localhost:5173` |
| `GATEWAY_TIMEOUT_CONEXION_MS` | Timeout de conexión hacia los servicios | `10000` |
| `GATEWAY_TIMEOUT_RESPUESTA` | Timeout de respuesta | `60s` |
| `GATEWAY_PROXIES_CONFIABLES` | Regex de IPs cuyas cabeceras `X-Forwarded-*` se aceptan | redes privadas |

## Pruebas

```bash
./mvnw test
```

`RutasGatewayTest` levanta un backend falso y comprueba cada ruta, la reescritura y que `/interno` dé 404.
