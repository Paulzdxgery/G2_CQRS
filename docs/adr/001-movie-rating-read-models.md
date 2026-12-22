# ADR 001: Synchronization for movie rating views

- Status: Accepted
- Date: 2026-12-22 (originally proposed 2026-12-21)

## Context

Movie rating commands must persist in PostgreSQL. Movie summaries and rankings are read-only Redis projections. Ratings can replace an existing customer and movie rating, so a projection must overwrite the customer's hash field and recompute its summary instead of incrementing counters blindly.

## Decision

- **Movie rating details and summary:** use immediate projection by default. The request returns after the projector updates Redis, which gives a clear read-after-write experience for the person rating a movie. If Redis is unavailable after the PostgreSQL commit, retain the confirmed command and rebuild Redis.
- **Top rated ranking:** use eventual projection for each `MovieRated` event, keyed by `movieId` so messages for one movie keep their partition order. Recompute the sorted-set score from the movie's rating hash. A scheduled PostgreSQL calculation repairs the ranking independently of the summary, and the on-demand rebuild restores all rating views.
- **Production evolution:** add a transactional outbox before relying on eventual Kafka delivery for business-critical analytics. The classroom implementation keeps the base repository's documented no-outbox behavior and demonstrates rebuild recovery.

## Experimental Evidence

Each series executed 20 consecutive ratings (`screeningId=1044`, `customerId=1`, `movieId=3`) via `docs/run-ratings.ps1`:

| Mode / Delay | Warm `POST` avg (#2–20) | Cold `POST` #1 | Observed `lag` (`[SYNC]`) | Stale reads right after `POST` |
| :--- | :---: | :---: | :---: | :---: |
| `EVENTUAL` · 0 ms | 19.63 ms | 272 ms | 12–18 ms (warm avg: 14.84 ms; #1: 194 ms) | 3 / 20 (#15, #16, #18) |
| `EVENTUAL` · 2000 ms | 19.53 ms | 544 ms | 13,501 → 41,057 ms *(cumulative queue, first 15 logged)* | 16 / 20 *(4 matched by chance)* |
| `EVENTUAL` · 5000 ms | 20.37 ms | 525 ms | 5,115 → 34,854 ms *(cumulative queue, first 7 logged)* | 16 / 20 *(4 matched by chance)* |
| `IMMEDIATE` | 23.42 ms | 460 ms | 10–15 ms (warm avg: 12.16 ms; #1: 34 ms) | 0 / 20 |

**Read comparison (PostgreSQL vs. Redis, `movieId=3`):**
- **PostgreSQL (`EXPLAIN ANALYZE` on `cinema.movie_rating`):** `0.738 ms` planning + `0.117 ms` execution (`0.855 ms` total) using a `Seq Scan` over 1 row.
- **Redis (`GET /api/movies/3/rating`):** `0–1 ms` warm query time (`2–3 ms` HTTP total; `10–17 ms` cold) reading the precomputed summary hash/key directly.

**Reliability checks:**
- **Scheduled repair:** `MovieRatingRanking` cron job recalculated and fixed an altered Redis ranking from PostgreSQL (`source=postgres redis=updated`).
- **On-demand rebuild:** `POST /api/administration/read-models/rebuild` restored 120 Redis keys in `232 ms` (and `463 ms` after Kafka restart).
- **Idempotency:** re-producing an identical `MovieRated` event kept the count at `1` and average at `5.0`.
- **Kafka outage:** stopping Kafka caused broker disconnection warnings (`localhost:9092`) and temporary staleness in Redis, while the updated rating persisted in PostgreSQL and recovered after restarting Kafka and running rebuild.

## Consequences

- `IMMEDIATE` adds only `~3–4 ms` to warm `POST` requests (`23.42 ms` vs. `19.53–20.37 ms` in `EVENTUAL`) while eliminating stale read-after-write responses (`0/20` vs. `3/20` even at `0 ms` delay).
- Under `EVENTUAL`, the HTTP write stays fast regardless of consumer delay, but artificial delays (`2000 ms`, `5000 ms`) create cumulative queueing (*head-of-line blocking*) and prolonged staleness (`>34–41 s` lag).
- With 1 row, PostgreSQL and Redis read latencies are similar (`~0.86 ms` vs. `0–1 ms`), but PostgreSQL performs a `Seq Scan` aggregation whose cost grows with data volume, whereas Redis stays constant-time without loading the transactional database.
- The current demo uses one mode for both views. The Kafka key orders events per movie, overwriting the customer field prevents double counting on redelivery, and the projector ignores timestamps equal to or older than the last update per customer and movie. Rebuild restores these timestamps from PostgreSQL. Synchronization inside one application instance does not coordinate independent replicas.