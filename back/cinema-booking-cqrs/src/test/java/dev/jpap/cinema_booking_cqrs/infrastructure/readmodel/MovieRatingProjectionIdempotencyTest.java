package dev.jpap.cinema_booking_cqrs.infrastructure.readmodel;

import dev.jpap.cinema_booking_cqrs.domain.event.MovieRated;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ZSetOperations;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovieRatingProjectionIdempotencyTest {

	@SuppressWarnings("unchecked")
	@Test
	void repeatedRatingEventLeavesOneCustomerRatingAndTheSameSummary() {
		StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
		HashOperations<String, Object, Object> hashOperations = mock(HashOperations.class);
		ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
		ZSetOperations<String, String> sortedSetOperations = mock(ZSetOperations.class);
		Map<Object, Object> storedRatings = new HashMap<>();
		when(redisTemplate.opsForHash()).thenReturn(hashOperations);
		when(redisTemplate.opsForValue()).thenReturn(valueOperations);
		when(redisTemplate.opsForZSet()).thenReturn(sortedSetOperations);
		when(hashOperations.entries(ReadModelKeys.movieRatings(42))).thenAnswer(invocation -> new HashMap<>(storedRatings));
		org.mockito.Mockito.doAnswer(invocation -> {
			storedRatings.put(invocation.getArgument(1), invocation.getArgument(2));
			return null;
		}).when(hashOperations).put(org.mockito.ArgumentMatchers.eq(ReadModelKeys.movieRatings(42)), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
		MovieRatingReadModelProjector projector = new MovieRatingReadModelProjector(redisTemplate, JsonMapper.builder().build());
		MovieRated movieRated = new MovieRated(UUID.randomUUID(), Instant.now(), UUID.randomUUID(), 17, 42, 4);

		projector.project(movieRated);
		when(hashOperations.get(ReadModelKeys.ratingTimes(42), "17")).thenReturn(movieRated.occurredAt().toString());
		projector.project(movieRated);
		projector.project(new MovieRated(UUID.randomUUID(), movieRated.occurredAt().minusSeconds(1),
				movieRated.movieRatingId(), 17, 42, 1));

		verify(hashOperations).put(ReadModelKeys.ratingTimes(42), "17", movieRated.occurredAt().toString());
		assertThat(storedRatings).containsOnlyKeys("17").containsEntry("17", "4");
		verify(valueOperations).set(
				org.mockito.ArgumentMatchers.eq(ReadModelKeys.movieRatingSummary(42)),
				org.mockito.ArgumentMatchers.argThat(summary -> summary.contains("\"count\":1") && summary.contains("\"average\":4")));
	}

}