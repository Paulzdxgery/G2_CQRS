package dev.jpap.cinema_booking_cqrs.infrastructure.persistence;

import dev.jpap.cinema_booking_cqrs.domain.port.MovieRatingRepository;
import dev.jpap.cinema_booking_cqrs.domain.rating.MovieRating;
import org.springframework.stereotype.Repository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Optional;

@Repository
class MovieRatingPersistenceAdapter implements MovieRatingRepository {

	private final MovieRatingJpaRepository movieRatingJpaRepository;

	MovieRatingPersistenceAdapter(MovieRatingJpaRepository movieRatingJpaRepository) {
		this.movieRatingJpaRepository = movieRatingJpaRepository;
	}

	@Override
	public Optional<MovieRating> findByCustomerIdAndMovieId(long customerId, long movieId) {
		return movieRatingJpaRepository.findByCustomerIdAndMovieId(customerId, movieId)
				.map(MovieRatingPersistenceAdapter::toDomain);
	}

	@Override
	public void save(MovieRating movieRating) {
		movieRatingJpaRepository.findById(movieRating.id()).ifPresentOrElse(
				storedRating -> storedRating.replaceRating(movieRating.stars(), movieRating.ratedAt()),
				() -> insert(movieRating));
	}

	private void insert(MovieRating movieRating) {
		try {
			movieRatingJpaRepository.saveAndFlush(new MovieRatingJpaEntity(
						movieRating.id(), movieRating.customerId(), movieRating.movieId(),
						movieRating.stars(), movieRating.ratedAt()));
		} catch (DataIntegrityViolationException exception) {
			if (!String.valueOf(exception.getMostSpecificCause().getMessage()).contains("movie_rating_customer_id_movie_id_key")) {
				throw exception;
			}
			throw new OptimisticLockingFailureException("Concurrent movie rating", exception);
		}
	}

	static MovieRating toDomain(MovieRatingJpaEntity movieRating) {
		return MovieRating.restore(movieRating.id(), movieRating.customerId(), movieRating.movieId(),
				movieRating.stars(), movieRating.ratedAt());
	}

}