package com.zad.codepred.dto;

import java.time.LocalDateTime;

import com.zad.codepred.entity.Reservation;
import com.zad.codepred.entity.ReservationStatus;

public record ReservationResponse(
		Long id,
		String roomName,
		String reservedBy,
		LocalDateTime startTime,
		LocalDateTime endTime,
		ReservationStatus status) {

	public static ReservationResponse from(Reservation reservation) {
		return new ReservationResponse(
				reservation.getId(),
				reservation.getRoomName(),
				reservation.getReservedBy(),
				reservation.getStartTime(),
				reservation.getEndTime(),
				reservation.getStatus());
	}

}
