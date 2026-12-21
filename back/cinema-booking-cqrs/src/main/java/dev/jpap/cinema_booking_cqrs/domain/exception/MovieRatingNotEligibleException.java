package dev.jpap.cinema_booking_cqrs.domain.exception;

public final class MovieRatingNotEligibleException extends BusinessRuleViolationException {

	public MovieRatingNotEligibleException() {
		super("A movie can be rated only after a confirmed screening purchase has started");
	}

	@Override
	public String ruleName() {
		return "MovieRatingNotEligible";
	}

}