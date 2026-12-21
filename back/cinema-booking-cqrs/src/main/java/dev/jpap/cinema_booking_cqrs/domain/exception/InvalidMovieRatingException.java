package dev.jpap.cinema_booking_cqrs.domain.exception;

public final class InvalidMovieRatingException extends BusinessRuleViolationException {

	public InvalidMovieRatingException(int stars) {
		super("Movie rating must be between 1 and 5 stars: " + stars);
	}

	@Override
	public String ruleName() {
		return "InvalidMovieRating";
	}

}