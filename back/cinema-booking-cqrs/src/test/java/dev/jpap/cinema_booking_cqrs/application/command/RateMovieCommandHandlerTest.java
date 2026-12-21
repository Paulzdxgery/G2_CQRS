package dev.jpap.cinema_booking_cqrs.application.command;

import dev.jpap.cinema_booking_cqrs.domain.exception.MovieRatingNotEligibleException;
import dev.jpap.cinema_booking_cqrs.domain.port.DomainEventPublisher;
import dev.jpap.cinema_booking_cqrs.domain.port.MovieRatingRepository;
import dev.jpap.cinema_booking_cqrs.domain.port.ScreeningRepository;
import dev.jpap.cinema_booking_cqrs.domain.port.TicketPurchaseRepository;
import dev.jpap.cinema_booking_cqrs.domain.screening.Screening;
import dev.jpap.cinema_booking_cqrs.domain.screening.ScreeningId;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateMovieCommandHandlerTest {

	@Test
	void rejectsCustomerWithoutConfirmedPurchase() {
		Instant currentTime = Instant.parse("2026-12-21T15:00:00Z");
		TransactionalCommandExecution commandExecution = mock(TransactionalCommandExecution.class);
		ScreeningRepository screeningRepository = mock(ScreeningRepository.class);
		TicketPurchaseRepository ticketPurchaseRepository = mock(TicketPurchaseRepository.class);
		MovieRatingRepository movieRatingRepository = mock(MovieRatingRepository.class);
		DomainEventPublisher domainEventPublisher = mock(DomainEventPublisher.class);
		Screening screening = mock(Screening.class);
		when(screeningRepository.findById(new ScreeningId(81))).thenReturn(Optional.of(screening));
		when(screeningRepository.findMovieIdById(new ScreeningId(81))).thenReturn(Optional.of(42L));
		when(screening.startsAt()).thenReturn(currentTime.minusSeconds(60));
		when(ticketPurchaseRepository.existsConfirmedByCustomerIdAndScreeningId(17, 81)).thenReturn(false);
		doAnswer(invocation -> {
			((Runnable) invocation.getArgument(2)).run();
			return null;
		}).when(commandExecution).execute(anyString(), anyString(), any(Runnable.class));
		RateMovieCommandHandler handler = new RateMovieCommandHandler(
				commandExecution, screeningRepository, ticketPurchaseRepository, movieRatingRepository,
				domainEventPublisher, Clock.fixed(currentTime, ZoneOffset.UTC));

		assertThatThrownBy(() -> handler.rateMovie(new RateMovieCommand(81, 17, 4)))
				.isInstanceOf(MovieRatingNotEligibleException.class);

		verify(movieRatingRepository, never()).save(any());
		verify(domainEventPublisher, never()).publish(any());
	}

	@Test
	void rejectsRatingBeforeTheScreeningStarts() {
		Instant currentTime = Instant.parse("2026-12-21T15:00:00Z");
		TransactionalCommandExecution commandExecution = mock(TransactionalCommandExecution.class);
		ScreeningRepository screeningRepository = mock(ScreeningRepository.class);
		TicketPurchaseRepository ticketPurchaseRepository = mock(TicketPurchaseRepository.class);
		Screening screening = mock(Screening.class);
		when(screeningRepository.findById(new ScreeningId(81))).thenReturn(Optional.of(screening));
		when(screeningRepository.findMovieIdById(new ScreeningId(81))).thenReturn(Optional.of(42L));
		when(screening.startsAt()).thenReturn(currentTime.plusSeconds(60));
		when(ticketPurchaseRepository.existsConfirmedByCustomerIdAndScreeningId(17, 81)).thenReturn(true);
		doAnswer(invocation -> {
			((Runnable) invocation.getArgument(2)).run();
			return null;
		}).when(commandExecution).execute(anyString(), anyString(), any(Runnable.class));
		RateMovieCommandHandler handler = new RateMovieCommandHandler(
				commandExecution, screeningRepository, ticketPurchaseRepository, mock(MovieRatingRepository.class),
				mock(DomainEventPublisher.class), Clock.fixed(currentTime, ZoneOffset.UTC));

		assertThatThrownBy(() -> handler.rateMovie(new RateMovieCommand(81, 17, 4)))
				.isInstanceOf(MovieRatingNotEligibleException.class);
	}

}