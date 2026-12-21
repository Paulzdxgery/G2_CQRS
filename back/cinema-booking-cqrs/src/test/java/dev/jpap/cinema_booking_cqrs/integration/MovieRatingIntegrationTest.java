package dev.jpap.cinema_booking_cqrs.integration;

import dev.jpap.cinema_booking_cqrs.application.query.MovieRatingsQueryPort;
import dev.jpap.cinema_booking_cqrs.infrastructure.synchronization.ondemand.ReadModelRebuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "cinema.synchronization.mode=IMMEDIATE")
@AutoConfigureMockMvc
class MovieRatingIntegrationTest {

	@Test
	void replacesRatingAndRestoresRedis(@Autowired JdbcClient database, @Autowired MockMvc client,
			@Autowired MovieRatingsQueryPort ratings, @Autowired ReadModelRebuilder rebuilder) throws Exception {
		assertThat(database.sql("select current_schema()").query(String.class).single()).isEqualTo("cinema_test");
		long movie = database.sql("insert into movie (id,title,duration_in_minutes,age_rating) " +
				"values (nextval('screening_id_seq'), 'Rating test', 90, 'PG') returning id").query(Long.class).single();
		long screening = TestScreenings.insertScreening(database, movie, 3, Instant.now().minusSeconds(300)).value();
		UUID purchase = UUID.randomUUID();
		try {
			String body = """
					{"screeningId":%d,"customerId":4,"stars":%d}
					""";
			client.perform(post("/api/movie-ratings").contentType(MediaType.APPLICATION_JSON)
					.content(body.formatted(screening, 3))).andExpect(status().is(422));
			database.sql("insert into ticket_purchase(id,customer_id,screening_id,total,status,purchased_at) " +
					"values (?,4,?,12,'CONFIRMED',now()-interval '1 hour')").params(purchase, screening).update();
			for (int stars : new int[]{2, 5}) {
				client.perform(post("/api/movie-ratings").contentType(MediaType.APPLICATION_JSON)
						.content(body.formatted(screening, stars))).andExpect(status().isCreated());
				assertThat(ratings.findRating(movie).average()).isEqualTo(stars);
				assertThat(ratings.findRating(movie).count()).isOne();
			}
			assertThat(database.sql("select stars from movie_rating where movie_id=?").param(movie)
					.query(Integer.class).single()).isEqualTo(5);
			rebuilder.rebuild();
			assertThat(ratings.findRating(movie).count()).isOne();
			assertThat(ratings.findTopRatedMovies(50)).anyMatch(entry -> entry.movieId() == movie && entry.average() == 5);
		} finally {
			database.sql("delete from movie_rating where movie_id=?").param(movie).update();
			database.sql("delete from ticket_purchase where id=?").param(purchase).update();
			database.sql("delete from screening where id=?").param(screening).update();
			database.sql("delete from movie where id=?").param(movie).update();
			rebuilder.rebuild();
		}
	}
}
