# ADR 001: Synchronization for movie rating views

- Status: proposed
- Date: 2026-12-21

## Context

Movie rating commands must persist in PostgreSQL. Movie summaries and rankings are read-only Redis projections. Ratings can replace an existing customer and movie rating, so a projection must overwrite the customer's hash field and recompute its summary instead of incrementing counters blindly.

## Decision

- **Movie rating details and summary:** use immediate projection by default. The request returns after the projector updates Redis, which gives a clear read-after-write experience for the person rating a movie. If Redis is unavailable after the PostgreSQL commit, retain the confirmed command and rebuild Redis.
- **Top rated ranking:** use eventual projection for each `MovieRated` event, keyed by `movieId` so messages for one movie keep their partition order. Recompute the sorted-set score from the movie's rating hash. A scheduled PostgreSQL calculation repairs the ranking independently of the summary, and the on-demand rebuild restores all rating views.
- **Production evolution:** add a transactional outbox before relying on eventual Kafka delivery for business-critical analytics. The classroom implementation keeps the base repository's documented no-outbox behavior and demonstrates rebuild recovery.

## Consequences

Immediate updates cost Redis work in the command's post-commit path. Eventual updates reduce that work in the request but add observable lag and need Kafka operations. The current demo uses one mode for both views. The Kafka key orders events per movie. Overwriting the customer field prevents double counting on consecutive delivery. The projector ignores timestamps equal to or older than the last update for each customer and movie. Rebuild restores these timestamps from PostgreSQL. Synchronization inside one application instance does not coordinate independent replicas. This ADR remains provisional until the 0, 2, and 5 second lag experiments are recorded.