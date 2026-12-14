package conf.live.cfp.event.adapter.in.web;

import java.time.LocalDate;
import java.util.UUID;

import conf.live.cfp.event.domain.Event;

record EventResponse(UUID id, String name, LocalDate date, LocalDate cfpDeadline) {

	static EventResponse from(Event event) {
		return new EventResponse(event.id().value(), event.name(), event.date(), event.cfpDeadline());
	}
}
