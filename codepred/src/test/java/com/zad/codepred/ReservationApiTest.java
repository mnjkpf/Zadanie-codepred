package com.zad.codepred;

import java.time.LocalDateTime;
import java.util.Locale;

import com.zad.codepred.entity.Reservation;
import com.zad.codepred.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ReservationApiTest {

	private static final String URL = "/api/reservations";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ReservationRepository repository;

	@BeforeEach
	void cleanDatabase() {
		repository.deleteAll();
	}

	@Test
	void createsReservation() throws Exception {
		create(" Sala A ", "10:00", "11:00").andExpect(status().isCreated());

		Long id = repository.findAll().getFirst().getId();
		mockMvc.perform(get(URL + "/" + id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.roomName").value("Sala A"))
				.andExpect(jsonPath("$.reservedBy").value("Jan Testowy"))
				.andExpect(jsonPath("$.startTime").value("2027-01-15T10:00:00"))
				.andExpect(jsonPath("$.endTime").value("2027-01-15T11:00:00"))
				.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void returnsLocationOfCreatedReservation() throws Exception {
		ResultActions result = create("Sala A", "10:00", "11:00");

		Long id = repository.findAll().getFirst().getId();
		result.andExpect(header().string("Location", URL + "/" + id));
	}

	@Test
	void rejectsInvalidPeriod() throws Exception {
		create("Sala A", "11:00", "10:00")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Invalid reservation period"));
	}

	@ParameterizedTest
	@CsvSource({
			"Sala A, 10:00, 11:00",
			"Sala A, 10:30, 11:30",
			"Sala A, 09:30, 10:30",
			"Sala A, 10:15, 10:45",
			"Sala A, 09:00, 12:00",
			"sala a, 10:00, 11:00" })
	void rejectsOverlapInSameRoom(String roomName, String start, String end) throws Exception {
		create("Sala A", "10:00", "11:00").andExpect(status().isCreated());

		create(roomName, start, end)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Reservation conflict"));
	}

	@ParameterizedTest
	@CsvSource({
			"Sala B, 10:00, 11:00",
			"Sala A, 11:00, 12:00",
			"Sala A, 09:00, 10:00" })
	void allowsOtherRoomAndAdjacentPeriods(String roomName, String start, String end) throws Exception {
		create("Sala A", "10:00", "11:00").andExpect(status().isCreated());

		create(roomName, start, end).andExpect(status().isCreated());
	}

	@Test
	void allowsBookingAgainAfterCancellation() throws Exception {
		create("Sala A", "10:00", "11:00").andExpect(status().isCreated());
		Long id = repository.findAll().getFirst().getId();

		mockMvc.perform(patch(URL + "/" + id + "/cancel"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));

		create("Sala A", "10:00", "11:00").andExpect(status().isCreated());
	}

	@Test
	void databaseRejectsOverlapThatBypassesService() {
		LocalDateTime start = LocalDateTime.of(2027, 1, 15, 10, 0);
		repository.saveAndFlush(new Reservation("Sala A", "Jan Testowy", start, start.plusHours(1)));

		var overlapping = new Reservation("sala a", "Anna Testowa", start.plusMinutes(30), start.plusHours(2));
		assertThatThrownBy(() -> repository.saveAndFlush(overlapping))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("no_overlapping_reservations");
	}

	@Test
	void listsReservationsSortedAndFilteredByRoom() throws Exception {
		create("Sala A", "12:00", "13:00");
		create("Sala B", "11:00", "12:00");
		create("Sala A", "10:00", "11:00");

		mockMvc.perform(get(URL))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].startTime").value("2027-01-15T10:00:00"))
				.andExpect(jsonPath("$[1].roomName").value("Sala B"));

		mockMvc.perform(get(URL).param("roomName", "sala a"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].startTime").value("2027-01-15T10:00:00"))
				.andExpect(jsonPath("$[1].startTime").value("2027-01-15T12:00:00"));
	}

	@Test
	void returnsNotFoundForUnknownId() throws Exception {
		mockMvc.perform(get(URL + "/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Reservation not found"));
		mockMvc.perform(patch(URL + "/999999/cancel")).andExpect(status().isNotFound());
	}

	@Test
	void reportsInvalidFields() throws Exception {
		String json = """
				{"roomName": " ", "reservedBy": "Jan Testowy", "startTime": "2027-01-15T10:00:00"}
				""";

		mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json).locale(Locale.of("pl")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.roomName").value("must not be blank"))
				.andExpect(jsonPath("$.errors.endTime").value("must not be null"))
				.andExpect(jsonPath("$.errors.reservedBy").doesNotExist());
	}

	@Test
	void rejectsMalformedInput() throws Exception {
		postJson("{\"startTime\": \"tomorrow\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
		mockMvc.perform(get(URL + "/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	private ResultActions create(String roomName, String start, String end) throws Exception {
		return postJson("""
				{
				  "roomName": "%s",
				  "reservedBy": "Jan Testowy",
				  "startTime": "2027-01-15T%s:00",
				  "endTime": "2027-01-15T%s:00"
				}
				""".formatted(roomName, start, end));
	}

	private ResultActions postJson(String json) throws Exception {
		return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json));
	}

}
