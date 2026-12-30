package com.zad.codepred.exception;

public class ReservationConflictException extends RuntimeException {

	public ReservationConflictException(String roomName) {
		super("Room '" + roomName + "' is already reserved in this period");
	}

}
