package conf.live.cfp.event.application.port.in;

import java.util.List;

import conf.live.cfp.event.domain.Event;

public interface ListEventsUseCase {

	List<Event> list();
}
