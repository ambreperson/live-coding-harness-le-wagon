package conf.live.cfp.event.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

class ListEventsServiceTest {

	private final InMemoryEventRepository repo = new InMemoryEventRepository();
	private final ListEventsService service = new ListEventsService(repo);

	@Test
	void should_return_events_sorted_by_date_ascending() {
		Event later = restored("Later", "2027-09-01");
		Event earliest = restored("Earliest", "2027-02-10");
		Event middle = restored("Middle", "2027-05-20");
		repo.save(later);
		repo.save(earliest);
		repo.save(middle);

		List<Event> events = service.list();

		assertThat(events).containsExactly(earliest, middle, later);
	}

	@Test
	void should_return_an_empty_list_when_no_event_exists() {
		assertThat(service.list()).isEmpty();
	}

	private static Event restored(String name, String date) {
		LocalDate eventDate = LocalDate.parse(date);
		return Event.restore(new EventId(UUID.randomUUID()), name, eventDate, eventDate.minusMonths(2));
	}
}
