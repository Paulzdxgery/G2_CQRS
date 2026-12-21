package dev.jpap.cinema_booking_cqrs.application.query;

import java.util.List;

public interface MovieRatingsQueryPort {

	MovieRatingSummaryView findRating(long movieId);

	List<TopRatedMovieView> findTopRatedMovies(int limit);

}