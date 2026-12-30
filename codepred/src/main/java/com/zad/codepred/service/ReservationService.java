package com.zad.codepred.service;

import java.util.List;

import com.zad.codepred.dto.CreateReservationRequest;
import com.zad.codepred.dto.ReservationResponse;
import com.zad.codepred.entity.Reservation;
import com.zad.codepred.exception.InvalidReservationPeriodException;
import com.zad.codepred.exception.ReservationConflictException;
import com.zad.codepred.exception.ReservationNotFoundException;
import com.zad.codepred.repository.ReservationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservationService {

	private static final String OVERLAP_CONSTRAINT = "no_overlapping_reservations";

	private final ReservationRepository repository;

	public ReservationService(ReservationRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public ReservationResponse create(CreateReservationRequest request) {
		if (!request.endTime().isAfter(request.startTime())) {
			throw new InvalidReservationPeriodException();
		}

		String roomName = request.roomName().strip();
		if (repository.existsActiveOverlap(roomName, request.startTime(), request.endTime())) {
			throw new ReservationConflictException(roomName);
		}

		Reservation reservation = new Reservation(roomName, request.reservedBy().strip(),
				request.startTime(), request.endTime());
		return ReservationResponse.from(save(reservation));
	}

	public ReservationResponse getById(Long id) {
		return ReservationResponse.from(findReservation(id));
	}

	public List<ReservationResponse> getAll(String roomName) {
		List<Reservation> reservations = roomName == null || roomName.isBlank()
				? repository.findAllByOrderByStartTime()
				: repository.findAllByRoomNameIgnoreCaseOrderByStartTime(roomName.strip());
		return reservations.stream().map(ReservationResponse::from).toList();
	}

	@Transactional
	public ReservationResponse cancel(Long id) {
		Reservation reservation = findReservation(id);
		reservation.cancel();
		return ReservationResponse.from(reservation);
	}

	private Reservation findReservation(Long id) {
		return repository.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
	}

	// A concurrent request may pass the overlap check too, then the database rejects one of them
	private Reservation save(Reservation reservation) {
		try {
			return repository.saveAndFlush(reservation);
		}
		catch (DataIntegrityViolationException ex) {
			String message = ex.getMostSpecificCause().getMessage();
			if (message != null && message.contains(OVERLAP_CONSTRAINT)) {
				throw new ReservationConflictException(reservation.getRoomName());
			}
			throw ex;
		}
		catch (PessimisticLockingFailureException ex) {
			// PostgreSQL can report two simultaneous overlapping inserts as a deadlock
			throw new ReservationConflictException(reservation.getRoomName());
		}
	}

}
