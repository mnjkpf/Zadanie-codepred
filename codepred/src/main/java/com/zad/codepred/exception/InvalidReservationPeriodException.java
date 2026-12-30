package com.zad.codepred.exception;

public class InvalidReservationPeriodException extends RuntimeException {

	public InvalidReservationPeriodException() {
		super("End time must be later than start time");
	}

}
