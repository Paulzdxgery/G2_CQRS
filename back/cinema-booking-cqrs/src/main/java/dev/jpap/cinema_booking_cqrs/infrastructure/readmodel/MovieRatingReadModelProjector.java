package dev.jpap.cinema_booking_cqrs.infrastructure.readmodel;

import dev.jpap.cinema_booking_cqrs.application.projection.ReadModelProjector;
import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingSummaryView;
import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingView;
import dev.jpap.cinema_booking_cqrs.application.query.TopRatedMovieView;
import dev.jpap.cinema_booking_cqrs.domain.event.MovieRated;
import dev.jpap.cinema_booking_cqrs.domain.shared.DomainEvent;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MovieRatingReadModelProjector implements ReadModelProjector {

	private final StringRedisTemplate stringRedisTemplate;
	private final JsonMapper jsonMapper;

	public MovieRatingReadModelProjector(StringRedisTemplate stringRedisTemplate, JsonMapper jsonMapper) {
		this.stringRedisTemplate = stringRedisTemplate;
		this.jsonMapper = jsonMapper;
	}

	@Override
	public boolean isInterestedIn(DomainEvent event) {
		return event instanceof MovieRated;
	}

	@Override
	public synchronized void project(DomainEvent event) {
		MovieRated movieRated = (MovieRated) event;
		String customer = Long.toString(movieRated.customerId());
		String timestamps = ReadModelKeys.ratingTimes(movieRated.movieId());
		Object previousTime = stringRedisTemplate.opsForHash().get(timestamps, customer);
		if (previousTime != null && !movieRated.occurredAt().isAfter(Instant.parse(previousTime.toString()))) {
			return;
		}
		stringRedisTemplate.opsForHash().put(
				ReadModelKeys.movieRatings(movieRated.movieId()),
				Long.toString(movieRated.customerId()), Integer.toString(movieRated.stars()));
		writeSummary(movieRated.movieId());
		stringRedisTemplate.opsForHash().put(timestamps, customer, movieRated.occurredAt().toString());
	}

	public synchronized void rebuild(List<StoredRating> ratings) {
		Map<Long, List<StoredRating>> ratingsByMovie = new LinkedHashMap<>();
		ratings.forEach(rating -> ratingsByMovie.computeIfAbsent(rating.movieId(), ignored -> new ArrayList<>()).add(rating));
		stringRedisTemplate.delete(ReadModelKeys.MOVIE_RANKING);
		ratingsByMovie.forEach((movieId, movieRatings) -> {
			Map<String, String> ratingFields = new LinkedHashMap<>();
			Map<String, String> timestamps = new LinkedHashMap<>();
			movieRatings.forEach(rating -> timestamps.put(Long.toString(rating.customerId()), rating.ratedAt().toString()));
			stringRedisTemplate.opsForHash().putAll(ReadModelKeys.ratingTimes(movieId), timestamps);
			movieRatings.forEach(rating -> ratingFields.put(Long.toString(rating.customerId()), Integer.toString(rating.stars())));
			stringRedisTemplate.opsForHash().putAll(ReadModelKeys.movieRatings(movieId), ratingFields);
			writeSummary(movieId);
		});
	}

	public synchronized void rebuildRanking(List<TopRatedMovieView> movies) {
		stringRedisTemplate.delete(List.of(ReadModelKeys.MOVIE_RANKING, ReadModelKeys.RANKING_COUNTS));
		movies.forEach(movie -> {
			String movieId = Long.toString(movie.movieId());
			stringRedisTemplate.opsForHash().put(ReadModelKeys.MOVIE_TITLES, movieId, movie.title());
			stringRedisTemplate.opsForHash().put(ReadModelKeys.RANKING_COUNTS, movieId, Long.toString(movie.count()));
			stringRedisTemplate.opsForZSet().add(ReadModelKeys.MOVIE_RANKING, movieId, movie.average());
		});
	}

	public record StoredRating(long movieId, long customerId, int stars, Instant ratedAt) {
	}

	private void writeSummary(long movieId) {
		Map<Object, Object> fields = stringRedisTemplate.opsForHash().entries(ReadModelKeys.movieRatings(movieId));
		List<MovieRatingView> ratings = fields.entrySet().stream()
				.map(entry -> new MovieRatingView(movieId, Long.parseLong(entry.getKey().toString()),
						Integer.parseInt(entry.getValue().toString())))
				.toList();
		double average = ratings.stream().mapToInt(MovieRatingView::stars).average().orElse(0.0);
		MovieRatingSummaryView summary = new MovieRatingSummaryView(movieId, average, ratings.size(), ratings);
		stringRedisTemplate.opsForValue().set(ReadModelKeys.movieRatingSummary(movieId), jsonMapper.writeValueAsString(summary));
		if (ratings.isEmpty()) {
			stringRedisTemplate.opsForZSet().remove(ReadModelKeys.MOVIE_RANKING, Long.toString(movieId));
		} else {
			stringRedisTemplate.opsForHash().put(ReadModelKeys.RANKING_COUNTS, Long.toString(movieId), Long.toString(summary.count()));
			stringRedisTemplate.opsForZSet().add(ReadModelKeys.MOVIE_RANKING, Long.toString(movieId), average);
		}
	}

}