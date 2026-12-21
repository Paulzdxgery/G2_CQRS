package dev.jpap.cinema_booking_cqrs.application.command;

public record RateMovieCommand(long screeningId, long customerId, int stars) {
}