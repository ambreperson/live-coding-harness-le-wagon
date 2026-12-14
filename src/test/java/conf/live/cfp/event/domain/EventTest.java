package conf.live.cfp.event.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class EventTest {

	private static final EventId ID = new EventId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
	private static final LocalDate DATE = LocalDate.of(2027, 3, 10);
	private static final LocalDate CFP_DEADLINE = LocalDate.of(2027, 1, 15);

	@Test
	void should_reject_a_blank_name() {
		assertThatThrownBy(() -> Event.create(ID, "   ", DATE, CFP_DEADLINE))
				.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void should_store_the_name_trimmed() {
		Event event = Event.create(ID, "  Devoxx  ", DATE, CFP_DEADLINE);

		assertThat(event.name()).isEqualTo("Devoxx");
	}

	@Test
	void should_reject_a_name_longer_than_150_characters() {
		String tooLong = "a".repeat(151);

		assertThatThrownBy(() -> Event.create(ID, tooLong, DATE, CFP_DEADLINE))
				.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void should_reject_a_missing_date() {
		assertThatThrownBy(() -> Event.create(ID, "Devoxx", null, CFP_DEADLINE))
				.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void should_reject_a_missing_cfp_deadline() {
		assertThatThrownBy(() -> Event.create(ID, "Devoxx", DATE, null))
				.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void should_reject_a_deadline_after_the_event_date() {
		assertThatThrownBy(() -> Event.create(ID, "Devoxx", DATE, DATE.plusDays(1)))
				.isInstanceOf(InvalidEventException.class);
	}

	@Test
	void should_accept_a_deadline_on_the_event_date() {
		Event event = Event.create(ID, "Devoxx", DATE, DATE);

		assertThat(event.cfpDeadline()).isEqualTo(DATE);
	}

	@Test
	void should_reject_a_missing_id() {
		assertThatThrownBy(() -> Event.create(null, "Devoxx", DATE, CFP_DEADLINE))
				.isInstanceOf(InvalidEventException.class);
	}
}
