ARQUITECTURA DE SOFTWARE     /     TEMA 2     •     22 DIC 2026

# Calificaciones de películas con CQRS

La implementación principal, las mediciones experimentales, el ADR final y las evidencias 5 a 9 están completados. Para la entrega del 23 de diciembre quedan pendientes las capturas 1 a 4, la exportación del informe final en PDF (máx. 5 páginas), el tag `homework-movie-ratings` y la presentación de 5 minutos.

## 1. Comandos

| Requisito | Estado |
| --- | --- |
| POST /api/movie-ratings con respuesta 201 | Implementado |
| Agregado MovieRating y evento MovieRated | Implementado |
| Tabla en PostgreSQL y migración V3 | Implementado |
| Validación de 1 a 5 estrellas | Implementado |
| Compra confirmada del cliente para esa función | Implementado |
| Validación de que la función ya empezó | Implementado |
| Un voto por cliente y película, con reemplazo al volver a calificar | Implementado |

## 2. Consultas e interfaz

| Requisito | Estado |
| --- | --- |
| Calificaciones por película, promedio, cantidad y ranking en Redis | Implementado |
| GET /api/movies/{movieId}/rating desde Redis | Implementado |
| GET /api/top-rated-movies desde Redis | Implementado |
| Promedio en cartelera y botón para calificar | Implementado |
| Vista de las películas mejor calificadas | Implementado |

## 3. Sincronización

| Requisito | Estado |
| --- | --- |
| Inmediata en la misma petición | Implementado |
| Eventual con Kafka y clave movieId para mantener el orden por película | Implementado |
| Ranking recalculado desde PostgreSQL con cron configurable | Implementado |
| Reconstrucción bajo demanda de las claves de Redis | Implementado |
| Proyección idempotente ante eventos repetidos | Implementado |

## 4. Experimentos

| Requisito | Estado |
| --- | --- |
| Ejecutar 20 calificaciones por serie con retrasos de 0, 2 y 5 s | Completado |
| Medir el lag de cada evento en modo eventual | Completado |
| Repetir en modo inmediato y comparar los tiempos HTTP | Completado |
| Detener Kafka, calificar y recuperar la consistencia con el rebuild | Completado |
| Comparar tiempos de lectura en PostgreSQL y Redis para una película | Completado |

Resultados obtenidos con `docs/run-ratings.ps1` (`screeningId=1044`, `customerId=1`, `movieId=3`, 20 peticiones por serie):

| Modo / retraso | `POST` HTTP prom. (en caliente, #2–20) | `POST` HTTP #1 (en frío) | `lag` observado (`[SYNC]`) | Lecturas desactualizadas tras `POST` |
| :--- | :---: | :---: | :---: | :---: |
| `EVENTUAL` · 0 ms | 19.63 ms | 272 ms | 12–18 ms (prom. 14.84 ms; #1: 194 ms) | 3 / 20 (#15, #16, #18) |
| `EVENTUAL` · 2000 ms | 19.53 ms | 544 ms | 13 501 → 41 057 ms *(cola acumulativa, primeros 15 eventos)* | 16 / 20 *(4 coinciden por azar)* |
| `EVENTUAL` · 5000 ms | 20.37 ms | 525 ms | 5 115 → 34 854 ms *(cola acumulativa, primeros 7 eventos)* | 16 / 20 *(4 coinciden por azar)* |
| `IMMEDIATE` | 23.42 ms | 460 ms | 10–15 ms (prom. 12.16 ms; #1: 34 ms) | 0 / 20 |

**Comparación de lectura (`movieId=3`):**
- **PostgreSQL (`EXPLAIN ANALYZE` sobre `cinema.movie_rating`):** `0.738 ms` de planificación + `0.117 ms` de ejecución (`0.855 ms` total) con `Seq Scan` sobre 1 fila.
- **Redis (`GET /api/movies/3/rating`):** `0–1 ms` en caliente (`2–3 ms` HTTP total; `10–17 ms` en frío) leyendo la proyección precalculada.

**Recuperación ante falla de Kafka:**
- Al detener `cinema-booking-cqrs-kafka-1`, la escritura se conservó en PostgreSQL y Redis quedó desactualizado temporalmente (`★ 5.0 · 1 calificaciones`). Tras reiniciar Kafka y ejecutar `POST /api/administration/read-models/rebuild`, se restauraron `120` claves en `463 ms` (`232 ms` en la prueba previa de rebuild) y la cartelera reflejó `★ 3.0 · 1 calificaciones`.

Los archivos CSV generados se encuentran en `docs/evidence/`.

## 5. Decisión y pruebas

Los reportes de Gradle registran 6 pruebas aprobadas y 0 fallidas. Cubren el rango de estrellas, la compra confirmada, el inicio de la función, el reemplazo y el evento `MovieRated`, la idempotencia y la reconstrucción de Redis.

El mini ADR de `docs/adr/001-movie-rating-read-models.md` pasó a estado **Aceptado**: se recomienda sincronización **inmediata** para el detalle y resumen de la película (solo añade ~3–4 ms en caliente y elimina lecturas desactualizadas) y **eventual** (Kafka / cron) para el ranking global.

## 6. Evidencias para el informe

| Requisito | Estado |
| --- | --- |
| 1. POST con respuesta 201 y fila nueva en PostgreSQL | Sin captura |
| 2. Intento inválido rechazado con 409 o 422 | Sin captura |
| 3. CMD, SYNC IMMEDIATE y respuesta HTTP en el mismo hilo | Sin captura |
| 4. Publicación en Kafka, respuesta HTTP, consumo con lag y mensaje en el topic | Sin captura |
| 5. Promedio en la web antes y después del retraso | Capturado |
| 6. Ranking alterado, log del job y ranking corregido en Redis | Capturado |
| 7. Claves borradas, petición de rebuild y claves restauradas | Capturado |
| 8. Evento procesado dos veces con el mismo promedio y cantidad | Capturado |
| 9. Kafka detenido, Redis desactualizado y recuperación frente a PostgreSQL | Capturado |

## Cierre del informe

Incluye una línea por captura que explique el cambio. Deben leerse la hora del log y el dato modificado. Para demostrar sincronización, acompaña la interfaz con la consola.