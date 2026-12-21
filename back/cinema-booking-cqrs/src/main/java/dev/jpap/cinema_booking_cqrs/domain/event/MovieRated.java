package dev.jpap.cinema_booking_cqrs.domain.event;

import dev.jpap.cinema_booking_cqrs.domain.shared.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record MovieRated(
		UUID eventId,
		Instant occurredAt,
		UUID movieRatingId,
		long customerId,
		long movieId,
		int stars) implements DomainEvent {

	@Override
	public String aggregateId() {
		return movieRatingId.toString();
	}

}