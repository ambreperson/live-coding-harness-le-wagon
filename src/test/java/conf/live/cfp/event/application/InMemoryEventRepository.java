package conf.live.cfp.event.application;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import conf.live.cfp.event.application.port.out.EventRepository;
import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

class InMemoryEventRepository implements EventRepository {

	private final Map<EventId, Event> store = new HashMap<>();

	@Override
	public Event save(Event event) {
		store.put(event.id(), event);
		return event;
	}

	@Override
	public List<Event> findAll() {
		return new ArrayList<>(store.values());
	}

	@Override
	public Optional<Event> findById(EventId id) {
		return Optional.ofNullable(store.get(id));
	}
}
