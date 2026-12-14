package conf.live.cfp.event.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import conf.live.cfp.event.application.port.in.CreateEventUseCase;
import conf.live.cfp.event.application.port.in.ListEventsUseCase;
import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

@WebMvcTest(EventController.class)
class EventControllerTest {

	private static final UUID EVENT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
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
}
