package conf.live.cfp.event.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import conf.live.cfp.event.application.port.in.CreateEventCommand;
import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.InvalidEventException;

class CreateEventServiceTest {

	private static final LocalDate DATE = LocalDate.parse("2027-04-15");
	private static final LocalDate DEADLINE = LocalDate.parse("2027-01-31");

	private final InMemoryEventRepository repo = new InMemoryEventRepository();
	private final CreateEventService service = new CreateEventService(repo);

	@Test
	void should_save_a_new_event_with_a_generated_id() {
		Event created = service.create(new CreateEventCommand("Devoxx", DATE, DEADLINE));

		assertThat(created.id()).isNotNull();
		assertThat(repo.findAll()).contains(created);
	}

	@Test
	void should_refuse_an_invalid_event_and_store_nothing() {
		LocalDate deadlineAfterDate = DATE.plusDays(1);

		assertThatThrownBy(() -> service.create(new CreateEventCommand("Devoxx", DATE, deadlineAfterDate)))
				.isInstanceOf(InvalidEventException.class);
		assertThat(repo.findAll()).isEmpty();
	}
}
