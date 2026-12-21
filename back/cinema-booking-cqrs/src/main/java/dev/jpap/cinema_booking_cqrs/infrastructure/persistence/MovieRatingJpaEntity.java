package dev.jpap.cinema_booking_cqrs.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movie_rating")
class MovieRatingJpaEntity {

	@Id
	private UUID id;
	private Long customerId;
	private Long movieId;
	private Integer stars;
	private Instant ratedAt;
	@Version
	private Long version;

	protected MovieRatingJpaEntity() {
	}

	MovieRatingJpaEntity(UUID id, Long customerId, Long movieId, Integer stars, Instant ratedAt) {
		this.id = id;
		this.customerId = customerId;
		this.movieId = movieId;
		this.stars = stars;
		this.ratedAt = ratedAt;
	}

	void replaceRating(int updatedStars, Instant updatedAt) {
		stars = updatedStars;
		ratedAt = updatedAt;
	}

	UUID id() { return id; }
	Long customerId() { return customerId; }
	Long movieId() { return movieId; }
	Integer stars() { return stars; }
	Instant ratedAt() { return ratedAt; }

}