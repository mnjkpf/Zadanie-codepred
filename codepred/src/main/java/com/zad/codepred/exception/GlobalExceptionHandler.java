package com.zad.codepred.exception;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Returns every error as a ProblemDetail. The base class already covers standard
 * Spring MVC errors, such as malformed JSON or a non-numeric id.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(ReservationNotFoundException.class)
	ProblemDetail handleNotFound(ReservationNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "Reservation not found", ex.getMessage());
	}

	@ExceptionHandler(ReservationConflictException.class)
	ProblemDetail handleConflict(ReservationConflictException ex) {
		return problem(HttpStatus.CONFLICT, "Reservation conflict", ex.getMessage());
	}

	@ExceptionHandler(InvalidReservationPeriodException.class)
	ProblemDetail handleInvalidPeriod(InvalidReservationPeriodException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid reservation period", ex.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errors = new TreeMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed", "Request contains invalid fields");
		problem.setProperty("errors", errors);
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}

}
