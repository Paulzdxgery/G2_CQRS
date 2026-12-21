package dev.jpap.cinema_booking_cqrs.infrastructure.web.command;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RateMovieRequest(
		@Positive long screeningId,
		@Positive long customerId,
		@NotNull BigDecimal stars) {

	int wholeStars() {
		try {
			return stars.intValueExact();
		} catch (ArithmeticException exception) {
			throw new IllegalArgumentException("Stars must be a whole number from 1 to 5");
		}
	}
}