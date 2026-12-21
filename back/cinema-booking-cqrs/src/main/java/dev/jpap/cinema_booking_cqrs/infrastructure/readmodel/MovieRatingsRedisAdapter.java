package dev.jpap.cinema_booking_cqrs.infrastructure.readmodel;

import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingSummaryView;
import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingsQueryPort;
import dev.jpap.cinema_booking_cqrs.application.query.TopRatedMovieView;
import dev.jpap.cinema_booking_cqrs.infrastructure.logging.QueryExecutionLogger;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Repository
class MovieRatingsRedisAdapter implements MovieRatingsQueryPort {

	private final StringRedisTemplate stringRedisTemplate;
	private final JsonMapper jsonMapper;
	private final QueryExecutionLogger queryExecutionLogger;

	MovieRatingsRedisAdapter(
			StringRedisTemplate stringRedisTemplate, JsonMapper jsonMapper, QueryExecutionLogger queryExecutionLogger) {
		this.stringRedisTemplate = stringRedisTemplate;
		this.jsonMapper = jsonMapper;
		this.queryExecutionLogger = queryExecutionLogger;
	}

	@Override
	public MovieRatingSummaryView findRating(long movieId) {
		return queryExecutionLogger.measure("MovieRating movie=%d".formatted(movieId), "redis", () -> {
			String summary = stringRedisTemplate.opsForValue().get(ReadModelKeys.movieRatingSummary(movieId));
			return summary == null ? new MovieRatingSummaryView(movieId, 0.0, 0, List.of())
					: jsonMapper.readValue(summary, MovieRatingSummaryView.class);
		});
	}

	@Override
	public List<TopRatedMovieView> findTopRatedMovies(int limit) {
		return queryExecutionLogger.measure("TopRatedMovies limit=%d".formatted(limit), "redis", () -> {
			var rankedMovies = stringRedisTemplate.opsForZSet().reverseRangeWithScores(ReadModelKeys.MOVIE_RANKING, 0, limit - 1L);
			if (rankedMovies == null) {
				return List.of();
			}
			return rankedMovies.stream().map(movie -> {
				String movieId = movie.getValue();
				Object title = stringRedisTemplate.opsForHash().get(ReadModelKeys.MOVIE_TITLES, movieId);
				Object count = stringRedisTemplate.opsForHash().get(ReadModelKeys.RANKING_COUNTS, movieId);
				return new TopRatedMovieView(Long.parseLong(movieId), title == null ? "Movie " + movieId : title.toString(),
						movie.getScore(), count == null ? 0 : Long.parseLong(count.toString()));
			}).toList();
		});
	}

}