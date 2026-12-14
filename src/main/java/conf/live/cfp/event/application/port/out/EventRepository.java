package conf.live.cfp.event.application.port.out;

import java.util.List;
import java.util.Optional;

import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

public interface EventRepository {

	Event save(Event event);

	List<Event> findAll();

	Optional<Event> findById(EventId id);
}
