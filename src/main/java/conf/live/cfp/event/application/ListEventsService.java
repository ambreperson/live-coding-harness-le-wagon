package conf.live.cfp.event.application;

import java.util.Comparator;
import java.util.List;

import conf.live.cfp.event.application.port.in.ListEventsUseCase;
import conf.live.cfp.event.application.port.out.EventRepository;
import conf.live.cfp.event.domain.Event;

public class ListEventsService implements ListEventsUseCase {

	private final EventRepository repository;

	public ListEventsService(EventRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<Event> list() {
		return repository.findAll().stream().sorted(Comparator.comparing(Event::date)).toList();
	}
}
