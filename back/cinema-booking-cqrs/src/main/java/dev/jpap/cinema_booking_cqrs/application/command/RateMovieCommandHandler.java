package dev.jpap.cinema_booking_cqrs.application.command;

import dev.jpap.cinema_booking_cqrs.domain.exception.MovieRatingNotEligibleException;
import dev.jpap.cinema_booking_cqrs.domain.exception.NotFoundException;
import dev.jpap.cinema_booking_cqrs.domain.port.DomainEventPublisher;
import dev.jpap.cinema_booking_cqrs.domain.port.MovieRatingRepository;
import dev.jpap.cinema_booking_cqrs.domain.port.ScreeningRepository;
import dev.jpap.cinema_booking_cqrs.domain.port.TicketPurchaseRepository;
import dev.jpap.cinema_booking_cqrs.domain.rating.MovieRating;
import dev.jpap.cinema_booking_cqrs.domain.screening.Screening;
import dev.jpap.cinema_booking_cqrs.domain.screening.ScreeningId;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class RateMovieCommandHandler {

	private final TransactionalCommandExecution commandExecution;
	private final ScreeningRepository screeningRepository;
	private final TicketPurchaseRepository ticketPurchaseRepository;
	private final MovieRatingRepository movieRatingRepository;
	private final DomainEventPublisher domainEventPublisher;
	private final Clock clock;

	public RateMovieCommandHandler(
			TransactionalCommandExecution commandExecution,
			ScreeningRepository screeningRepository,
			TicketPurchaseRepository ticketPurchaseRepository,
			MovieRatingRepository movieRatingRepository,
			DomainEventPublisher domainEventPublisher,
			Clock clock) {
		this.commandExecution = commandExecution;
		this.screeningRepository = screeningRepository;
		this.ticketPurchaseRepository = ticketPurchaseRepository;
		this.movieRatingRepository = movieRatingRepository;
		this.domainEventPublisher = domainEventPublisher;
		this.clock = clock;
	}

	public UUID rateMovie(RateMovieCommand command) {
		AtomicReference<UUID> movieRatingId = new AtomicReference<>();
		commandExecution.execute("RateMovie", "screening=%d customer=%d stars=%d".formatted(
				command.screeningId(), command.customerId(), command.stars()),
				() -> movieRatingId.set(rateAndStore(command)));
		return movieRatingId.get();
	}

	private UUID rateAndStore(RateMovieCommand command) {
		ScreeningId screeningId = new ScreeningId(command.screeningId());
		Screening screening = screeningRepository.findById(screeningId)
				.orElseThrow(() -> new NotFoundException("Screening", command.screeningId()));
		long movieId = screeningRepository.findMovieIdById(screeningId)
				.orElseThrow(() -> new NotFoundException("Screening", command.screeningId()));
		if (!clock.instant().isAfter(screening.startsAt())
				|| !ticketPurchaseRepository.existsConfirmedByCustomerIdAndScreeningId(
						command.customerId(), command.screeningId())) {
			throw new MovieRatingNotEligibleException();
		}
		MovieRating movieRating = movieRatingRepository.findByCustomerIdAndMovieId(command.customerId(), movieId)
				.map(existingRating -> {
					existingRating.replaceRating(command.stars(), clock.instant());
					return existingRating;
				})
				.orElseGet(() -> MovieRating.create(UUID.randomUUID(), command.customerId(), movieId,
						command.stars(), clock.instant()));
		movieRatingRepository.save(movieRating);
		domainEventPublisher.publish(movieRating.releaseRegisteredEvents());
		return movieRating.id();
	}

}