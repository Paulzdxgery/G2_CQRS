package dev.jpap.cinema_booking_cqrs.application.query;

public record MovieRatingView(long movieId, long customerId, int stars) {
}