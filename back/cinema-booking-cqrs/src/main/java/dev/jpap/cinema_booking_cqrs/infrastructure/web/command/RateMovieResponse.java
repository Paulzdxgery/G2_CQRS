package dev.jpap.cinema_booking_cqrs.infrastructure.web.command;

import java.util.UUID;

public record RateMovieResponse(UUID movieRatingId) {
}