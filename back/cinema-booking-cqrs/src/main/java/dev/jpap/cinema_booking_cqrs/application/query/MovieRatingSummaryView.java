package dev.jpap.cinema_booking_cqrs.application.query;

import java.util.List;

public record MovieRatingSummaryView(long movieId, double average, long count, List<MovieRatingView> ratings) {
}