package dev.jpap.cinema_booking_cqrs.domain.port;

import dev.jpap.cinema_booking_cqrs.domain.rating.MovieRating;

import java.util.Optional;

public interface MovieRatingRepository {

	Optional<MovieRating> findByCustomerIdAndMovieId(long customerId, long movieId);

	void save(MovieRating movieRating);

}