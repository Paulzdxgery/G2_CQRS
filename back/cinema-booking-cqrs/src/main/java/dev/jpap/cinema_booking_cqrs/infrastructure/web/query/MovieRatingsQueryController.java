package dev.jpap.cinema_booking_cqrs.infrastructure.web.query;

import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingSummaryView;
import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingsQueryPort;
import dev.jpap.cinema_booking_cqrs.application.query.TopRatedMovieView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
class MovieRatingsQueryController {

	private final MovieRatingsQueryPort movieRatingsQueryPort;

	MovieRatingsQueryController(MovieRatingsQueryPort movieRatingsQueryPort) {
		this.movieRatingsQueryPort = movieRatingsQueryPort;
	}

	@GetMapping("/movies/{movieId}/rating")
	MovieRatingSummaryView findMovieRating(@PathVariable long movieId) {
		return movieRatingsQueryPort.findRating(movieId);
	}

	@GetMapping("/top-rated-movies")
	List<TopRatedMovieView> findTopRatedMovies(@RequestParam(defaultValue = "10") int limit) {
		return movieRatingsQueryPort.findTopRatedMovies(Math.min(50, Math.max(1, limit)));
	}

}