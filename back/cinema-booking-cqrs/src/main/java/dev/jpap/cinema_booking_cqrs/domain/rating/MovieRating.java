package dev.jpap.cinema_booking_cqrs.domain.rating;

import dev.jpap.cinema_booking_cqrs.domain.event.MovieRated;
import dev.jpap.cinema_booking_cqrs.domain.exception.InvalidMovieRatingException;
import dev.jpap.cinema_booking_cqrs.domain.shared.AggregateRoot;

import java.time.Instant;
import java.util.UUID;

public class MovieRating extends AggregateRoot {

	private final UUID id;
	private final long customerId;
	private final long movieId;
	private int stars;
	private Instant ratedAt;

	private MovieRating(UUID id, long customerId, long movieId, int stars, Instant ratedAt) {
		this.id = id;
		this.customerId = customerId;
		this.movieId = movieId;
		this.stars = stars;
		this.ratedAt = ratedAt;
	}

	public static MovieRating create(UUID id, long customerId, long movieId, int stars, Instant ratedAt) {
		MovieRating movieRating = new MovieRating(id, customerId, movieId, stars, null);
		movieRating.replaceRating(stars, ratedAt);
		return movieRating;
	}

	public static MovieRating restore(UUID id, long customerId, long movieId, int stars, Instant ratedAt) {
		return new MovieRating(id, customerId, movieId, stars, ratedAt);
	}

	public void replaceRating(int updatedStars, Instant currentTime) {
		if (updatedStars < 1 || updatedStars > 5) {
			throw new InvalidMovieRatingException(updatedStars);
		}
		stars = updatedStars;
		ratedAt = ratedAt != null && !currentTime.isAfter(ratedAt) ? ratedAt.plusNanos(1000) : currentTime;
		registerEvent(new MovieRated(UUID.randomUUID(), ratedAt, id, customerId, movieId, stars));
	}

	public UUID id() {
		return id;
	}

	public long customerId() {
		return customerId;
	}

	public long movieId() {
		return movieId;
	}

	public int stars() {
		return stars;
	}

	public Instant ratedAt() {
		return ratedAt;
	}

}