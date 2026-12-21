package dev.jpap.cinema_booking_cqrs.infrastructure.synchronization.scheduled;

import dev.jpap.cinema_booking_cqrs.application.query.TopRatedMovieView;
import dev.jpap.cinema_booking_cqrs.infrastructure.readmodel.MovieRatingReadModelProjector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
class MovieRatingRankingScheduledJob {

	private static final Logger JOB_LOGGER = LoggerFactory.getLogger("cinema.JOB");
	private static final String RANKING_FROM_POSTGRES = """
			select movie_rating.movie_id, movie.title, avg(movie_rating.stars) as average, count(*) as rating_count
			from movie_rating
			join movie on movie.id = movie_rating.movie_id
			group by movie_rating.movie_id, movie.title
			order by average desc, rating_count desc, movie_rating.movie_id
			""";

	private final JdbcClient jdbcClient;
	private final MovieRatingReadModelProjector movieRatingReadModelProjector;

	MovieRatingRankingScheduledJob(JdbcClient jdbcClient, MovieRatingReadModelProjector movieRatingReadModelProjector) {
		this.jdbcClient = jdbcClient;
		this.movieRatingReadModelProjector = movieRatingReadModelProjector;
	}

	@Scheduled(cron = "${cinema.synchronization.movie-rating-ranking.cron}")
	void rebuildRanking() {
		long startedAtNanoseconds = System.nanoTime();
		List<TopRatedMovieView> movies = jdbcClient.sql(RANKING_FROM_POSTGRES)
				.query((resultSet, rowNumber) -> new TopRatedMovieView(
						resultSet.getLong("movie_id"), resultSet.getString("title"),
						resultSet.getDouble("average"), resultSet.getLong("rating_count")))
				.list();
		movieRatingReadModelProjector.rebuildRanking(movies);
		JOB_LOGGER.info("MovieRatingRanking movies={} source=postgres redis=updated total={}ms",
				movies.size(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanoseconds));
	}

}