package com.zad.codepred.exception;

public class ReservationNotFoundException extends RuntimeException {

	public ReservationNotFoundException(Long id) {
		super("Reservation with id " + id + " does not exist");
	}

}
