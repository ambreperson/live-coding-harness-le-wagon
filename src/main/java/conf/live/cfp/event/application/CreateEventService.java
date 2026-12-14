package conf.live.cfp.event.application;

import conf.live.cfp.event.application.port.in.CreateEventCommand;
import conf.live.cfp.event.application.port.in.CreateEventUseCase;
import conf.live.cfp.event.application.port.out.EventRepository;
import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

public class CreateEventService implements CreateEventUseCase {

	private final EventRepository repository;

	public CreateEventService(EventRepository repository) {
		this.repository = repository;
	}

	@Override
	public Event create(CreateEventCommand command) {
		Event event = Event.create(EventId.generate(), command.name(), command.date(), command.cfpDeadline());
		return repository.save(event);
	}
}
