package com.zad.codepred.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.zad.codepred.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

	List<Reservation> findAllByOrderByStartTime();

	List<Reservation> findAllByRoomNameIgnoreCaseOrderByStartTime(String roomName);

	@Query("""
			select count(r) > 0
			from Reservation r
			where lower(r.roomName) = lower(:roomName)
			  and r.status = com.zad.codepred.entity.ReservationStatus.ACTIVE
			  and r.startTime < :endTime
			  and r.endTime > :startTime
			""")
	boolean existsActiveOverlap(@Param("roomName") String roomName,
			@Param("startTime") LocalDateTime startTime,
			@Param("endTime") LocalDateTime endTime);

}
