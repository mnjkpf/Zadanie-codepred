package com.zad.codepred.controller;

import java.net.URI;
import java.util.List;

import com.zad.codepred.dto.CreateReservationRequest;
import com.zad.codepred.dto.ReservationResponse;
import com.zad.codepred.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

	private final ReservationService service;

	public ReservationController(ReservationService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<ReservationResponse> create(@Valid @RequestBody CreateReservationRequest request) {
		ReservationResponse created = service.create(request);
		return ResponseEntity.created(URI.create("/api/reservations/" + created.id())).body(created);
	}

	@GetMapping("/{id}")
	public ReservationResponse getById(@PathVariable Long id) {
		return service.getById(id);
	}

	@GetMapping
	public List<ReservationResponse> getAll(@RequestParam(required = false) String roomName) {
		return service.getAll(roomName);
	}

	@PatchMapping("/{id}/cancel")
	public ReservationResponse cancel(@PathVariable Long id) {
		return service.cancel(id);
	}

}
