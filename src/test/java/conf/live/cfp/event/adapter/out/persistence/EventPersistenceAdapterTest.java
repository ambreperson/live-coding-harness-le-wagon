package conf.live.cfp.event.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import jakarta.persistence.EntityManager;

import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

@DataJpaTest
@Import(EventPersistenceAdapter.class)
class EventPersistenceAdapterTest {

	@Autowired
	private EventPersistenceAdapter adapter;

	@Autowired
	private EntityManager entityManager;

	@Test
	void should_persist_and_reload_an_event_field_by_field() {
		Event event = Event.restore(EventId.generate(), "Devoxx France", LocalDate.parse("2027-04-15"),
				LocalDate.parse("2027-01-31"));

		adapter.save(event);
		entityManager.flush();
		entityManager.clear();

		Event reloaded = adapter.findById(event.id()).orElseThrow();
		assertThat(reloaded.id()).isEqualTo(event.id());
		assertThat(reloaded.name()).isEqualTo(event.name());
		assertThat(reloaded.date()).isEqualTo(event.date());
		assertThat(reloaded.cfpDeadline()).isEqualTo(event.cfpDeadline());
	}
}
