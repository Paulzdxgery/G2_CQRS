package dev.jpap.cinema_booking_cqrs.domain.rating;

import dev.jpap.cinema_booking_cqrs.domain.event.MovieRated;
import dev.jpap.cinema_booking_cqrs.domain.exception.InvalidMovieRatingException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MovieRatingTest {

	@Test
	void replacementRegistersMovieRatedEventAndKeepsIdentity() {
		UUID ratingId = UUID.randomUUID();
		MovieRating movieRating = MovieRating.restore(ratingId, 17, 42, 3, Instant.parse("2026-12-21T12:00:00Z"));

		movieRating.replaceRating(5, Instant.parse("2026-12-21T12:01:00Z"));

		assertThat(movieRating.id()).isEqualTo(ratingId);
		assertThat(movieRating.stars()).isEqualTo(5);
		assertThat(movieRating.releaseRegisteredEvents()).singleElement().isInstanceOfSatisfying(MovieRated.class, event -> {
			assertThat(event.customerId()).isEqualTo(17);
			assertThat(event.movieId()).isEqualTo(42);
			assertThat(event.stars()).isEqualTo(5);
		});
	}

	@Test
	void rejectsRatingsOutsideOneToFiveStars() {
		MovieRating movieRating = MovieRating.restore(UUID.randomUUID(), 17, 42, 3, Instant.now());

		assertThatThrownBy(() -> movieRating.replaceRating(6, Instant.now()))
				.isInstanceOf(InvalidMovieRatingException.class);
	}

}