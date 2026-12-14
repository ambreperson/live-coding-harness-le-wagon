package conf.live.cfp.event.application.port.in;

import conf.live.cfp.event.domain.Event;

public interface CreateEventUseCase {

	Event create(CreateEventCommand command);
}
