package conf.live.cfp.event.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import conf.live.cfp.event.application.CreateEventService;
import conf.live.cfp.event.application.ListEventsService;
import conf.live.cfp.event.application.port.in.CreateEventUseCase;
import conf.live.cfp.event.application.port.in.ListEventsUseCase;
import conf.live.cfp.event.application.port.out.EventRepository;

/** Composition root of the event domain: the only place where use cases are bound to their adapters. */
@Configuration
class EventConfiguration {

	@Bean
	CreateEventUseCase createEventUseCase(EventRepository repository) {
		return new CreateEventService(repository);
	}

	@Bean
	ListEventsUseCase listEventsUseCase(EventRepository repository) {
		return new ListEventsService(repository);
	}
}
