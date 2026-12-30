package com.zad.codepred.service;

import java.time.LocalDateTime;
import java.util.Optional;

import com.zad.codepred.dto.CreateReservationRequest;
import com.zad.codepred.entity.Reservation;
import com.zad.codepred.entity.ReservationStatus;
import com.zad.codepred.exception.InvalidReservationPeriodException;
import com.zad.codepred.exception.ReservationNotFoundException;
import com.zad.codepred.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

	private static final LocalDateTime START = LocalDateTime.of(2027, 1, 15, 10, 0);

	@Mock
	private ReservationRepository repository;

	@InjectMocks
	private ReservationService service;

	@ParameterizedTest
	@ValueSource(longs = { 0, -30 })
	void rejectsEndTimeThatIsNotAfterStartTime(long durationInMinutes) {
		var request = new CreateReservationRequest("Sala A", "Jan Testowy", START, START.plusMinutes(durationInMinutes));

		assertThatThrownBy(() -> service.create(request)).isInstanceOf(InvalidReservationPeriodException.class);
		verifyNoInteractions(repository);
	}

	@Test
	void throwsWhenReservationDoesNotExist() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.getById(99L)).isInstanceOf(ReservationNotFoundException.class);
		assertThatThrownBy(() -> service.cancel(99L)).isInstanceOf(ReservationNotFoundException.class);
	}

	@Test
	void cancellingTwiceKeepsReservationCancelled() {
		var reservation = new Reservation("Sala A", "Jan Testowy", START, START.plusHours(1));
		when(repository.findById(1L)).thenReturn(Optional.of(reservation));

		assertThat(service.cancel(1L).status()).isEqualTo(ReservationStatus.CANCELLED);
		assertThat(service.cancel(1L).status()).isEqualTo(ReservationStatus.CANCELLED);
	}

}
