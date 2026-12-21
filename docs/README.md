ARQUITECTURA DE SOFTWARE     /     TEMA 2     •     21 DIC 2026

# Calificaciones de películas con CQRS

La implementación principal está desarrollada. Para la entrega del 23 de diciembre faltan las mediciones, las capturas y el informe final.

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

## Alcance de la revisión

Se revisaron el código local y los reportes existentes de Gradle. Queda verificar el flujo completo con los servicios en ejecución. Las pruebas no se volvieron a ejecutar.

## Pendientes para la entrega

## 4. Experimentos

| Requisito | Estado |
| --- | --- |
| Ejecutar 20 calificaciones por serie con retrasos de 0, 2 y 5 s | Pendiente |
| Medir el lag de cada evento en modo eventual | Pendiente |
| Repetir en modo inmediato y comparar los tiempos HTTP | Pendiente |
| Detener Kafka, calificar y recuperar la consistencia con el rebuild | Pendiente |
| Comparar tiempos de lectura en PostgreSQL y Redis para una película | Pendiente |

El script docs/run-ratings.ps1 repite 20 veces el voto de un cliente. La guía docs/movie-rating-experiments.md explica cómo medir los tiempos. No se encontraron resultados registrados.

## 5. Decisión y pruebas

Los reportes de Gradle registran 6 pruebas aprobadas y 0 fallidas. Cubren el rango de estrellas, la compra confirmada, el inicio de la función, el reemplazo y el evento MovieRated, la idempotencia y la reconstrucción de Redis.

El mini ADR de docs/adr/001-movie-rating-read-models.md propone sincronización inmediata para el detalle y el resumen, y eventual para el ranking. Sigue provisional hasta analizar las mediciones. La demostración actual usa un mismo modo para ambas vistas.

## 6. Evidencias pendientes para el informe

| Requisito | Estado |
| --- | --- |
| 1. POST con respuesta 201 y fila nueva en PostgreSQL | Sin captura |
| 2. Intento inválido rechazado con 409 o 422 | Sin captura |
| 3. CMD, SYNC IMMEDIATE y respuesta HTTP en el mismo hilo | Sin captura |
| 4. Publicación en Kafka, respuesta HTTP, consumo con lag y mensaje en el topic | Sin captura |
| 5. Promedio en la web antes y después del retraso | Sin captura |
| 6. Ranking alterado, log del job y ranking corregido en Redis | Sin captura |
| 7. Claves borradas, petición de rebuild y claves restauradas | Sin captura |
| 8. Evento procesado dos veces con el mismo promedio y cantidad | Sin captura |
| 9. Kafka detenido, Redis desactualizado y recuperación frente a PostgreSQL | Sin captura |

## Cierre del informe

Incluye una línea por captura que explique el cambio. Deben leerse la hora del log y el dato modificado. Para demostrar sincronización, acompaña la interfaz con la consola. Finaliza el ADR con los resultados de los experimentos.

