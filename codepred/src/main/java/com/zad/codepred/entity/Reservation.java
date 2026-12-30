package com.zad.codepred.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservations")
public class Reservation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String roomName;

	@Column(nullable = false, length = 150)
	private String reservedBy;

	@Column(nullable = false)
	private LocalDateTime startTime;

	@Column(nullable = false)
	private LocalDateTime endTime;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReservationStatus status;

	// Required by JPA
	protected Reservation() {
	}

	public Reservation(String roomName, String reservedBy, LocalDateTime startTime, LocalDateTime endTime) {
		this.roomName = roomName;
		this.reservedBy = reservedBy;
		this.startTime = startTime;
		this.endTime = endTime;
		this.status = ReservationStatus.ACTIVE;
	}

	public void cancel() {
		this.status = ReservationStatus.CANCELLED;
	}

	public Long getId() {
		return id;
	}

	public String getRoomName() {
		return roomName;
	}

	public String getReservedBy() {
		return reservedBy;
	}

	public LocalDateTime getStartTime() {
		return startTime;
	}

	public LocalDateTime getEndTime() {
		return endTime;
	}

	public ReservationStatus getStatus() {
		return status;
	}

}
