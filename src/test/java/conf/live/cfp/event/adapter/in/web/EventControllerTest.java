package conf.live.cfp.event.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import conf.live.cfp.event.application.port.in.CreateEventCommand;
import conf.live.cfp.event.application.port.in.CreateEventUseCase;
import conf.live.cfp.event.application.port.in.ListEventsUseCase;
import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;
import conf.live.cfp.event.domain.InvalidEventException;

@WebMvcTest(EventController.class)
class EventControllerTest {

	private static final UUID EVENT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
	private static final UUID OTHER_EVENT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
	private static final LocalDate EVENT_DATE = LocalDate.parse("2027-03-15");
	private static final LocalDate CFP_DEADLINE = LocalDate.parse("2027-01-31");

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CreateEventUseCase createEvent;

	@MockitoBean
	private ListEventsUseCase listEvents;

	@Test
	void should_answer_201_with_location_when_creating_an_event() {
		given(createEvent.create(any())).willReturn(Event.restore(new EventId(EVENT_ID), "Devoxx France",
				EVENT_DATE, CFP_DEADLINE));

		var result = mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Devoxx France", "date": "2027-03-15", "cfpDeadline": "2027-01-31"}
				""").exchange();

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(result).headers().hasValue("Location", "http://localhost/events/" + EVENT_ID);
		assertThat(result).bodyJson().extractingPath("$.id").isEqualTo(EVENT_ID.toString());
		assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("Devoxx France");
	}

	@Test
	void should_pass_the_name_and_dates_to_the_use_case() {
		given(createEvent.create(any())).willReturn(Event.restore(new EventId(EVENT_ID), "Devoxx France",
				EVENT_DATE, CFP_DEADLINE));

		mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Devoxx France", "date": "2027-03-15", "cfpDeadline": "2027-01-31"}
				""").exchange();

		ArgumentCaptor<CreateEventCommand> command = ArgumentCaptor.forClass(CreateEventCommand.class);
		verify(createEvent).create(command.capture());
		assertThat(command.getValue().name()).isEqualTo("Devoxx France");
		assertThat(command.getValue().date()).isEqualTo(EVENT_DATE);
		assertThat(command.getValue().cfpDeadline()).isEqualTo(CFP_DEADLINE);
	}

	@Test
	void should_answer_400_listing_missing_fields_under_errors() {
		var result = mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"cfpDeadline": "2027-01-31"}
						""").exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(result).bodyJson().extractingPath("$.errors.name").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.errors.date").isNotNull();
		verifyNoInteractions(createEvent);
	}

	@Test
	void should_answer_400_when_the_domain_rejects_the_event() {
		given(createEvent.create(any())).willThrow(new InvalidEventException("cfp deadline must be before the event"));

		var result = mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Devoxx France", "date": "2027-03-15", "cfpDeadline": "2027-04-01"}
				""").exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("cfp deadline must be before the event");
	}

	@Test
	void should_answer_200_with_all_events_on_get() {
		given(listEvents.list()).willReturn(List.of(
				Event.restore(new EventId(EVENT_ID), "Devoxx France", EVENT_DATE, CFP_DEADLINE),
				Event.restore(new EventId(OTHER_EVENT_ID), "Mix-IT", LocalDate.parse("2027-06-10"),
						LocalDate.parse("2027-04-30"))));

		var result = mvc.get().uri("/events").exchange();

		assertThat(result).hasStatus(HttpStatus.OK);
		assertThat(result).bodyJson().extractingPath("$.length()").isEqualTo(2);
		assertThat(result).bodyJson().extractingPath("$[0].id").isEqualTo(EVENT_ID.toString());
		assertThat(result).bodyJson().extractingPath("$[1].name").isEqualTo("Mix-IT");
	}
}
