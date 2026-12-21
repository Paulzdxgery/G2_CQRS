# Movie rating synchronization experiments

Record results from the same 20-rating sequence in `IMMEDIATE` mode and `EVENTUAL` mode with artificial delays of 0s, 2s, and 5s. Restart the backend for each mode so the active configuration is unambiguous.

For every run, record the configured mode, delay, start time, end time, the 20 HTTP response times, each `[KAFKA] published` timestamp when applicable, and each `[SYNC]` timestamp and `lag` value. Compare the request duration in `[CMD]` with projection lag. Use the movie rating summary endpoint and Redis Insight to confirm the final count and average.

For the Kafka outage run, stop the Kafka service, submit an eligible rating in `EVENTUAL` mode, capture the `[KAFKA] lost` log and stale Redis summary, restart Kafka, call `POST /api/administration/read-models/rebuild`, then compare Redis with the PostgreSQL rows. The base intentionally has no outbox, so a lost event is repaired by rebuild.

For the storage comparison, time repeated reads of one movie's ratings using PostgreSQL SQL and Redis `HGETALL cinema:movie-ratings:<movieId>:ratings`. Record the query, row count, median duration, and environment for each store.

Keep screenshots in `docs/evidence/`. Each screenshot caption should state the visible timestamp and the field that changed. Capture the HTTP result together with backend logs when demonstrating synchronization.

No experiment results are included until the services can be run and measured on the local machine.
## Ejecución en este equipo

Desde la raíz, usa docker compose -p cinema-ratings up -d postgres redis kafka. Para iniciar el backend desde back/cinema-booking-cqrs selecciona el JDK 25 y ejecuta .\gradlew.bat bootRun. Desde front ejecuta npm run dev. El backend local usa el puerto 18080.

Busca una compra válida en PostgreSQL con esta consulta.

    select customer_id, screening_id, movie_id, starts_at
    from cinema.ticket_purchase join cinema.screening on screening.id = ticket_purchase.screening_id
    where status = 'CONFIRMED' and starts_at < now();

Ejecuta desde la raíz con los valores de la misma fila. Cada serie reemplaza el voto de ese cliente 20 veces y termina en 5 estrellas. Utiliza datos de práctica.

    .\docs\run-ratings.ps1 -ScreeningId 1000 -CustomerId 1 -MovieId 1

Los identificadores son ilustrativos. El CSV registra el tiempo HTTP y el estado observado al consultar. Para calcular el lag utiliza las 20 líneas de SYNC MovieRated correspondientes y espera a que termine el consumidor antes de cambiar el modo. Con 5 segundos por evento, una serie en una partición puede tardar más de 100 segundos.
