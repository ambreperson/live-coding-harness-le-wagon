package conf.live.cfp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import conf.live.cfp.event.application.port.out.EventRepository;
import conf.live.cfp.proposal.application.port.out.EventCatalog;

/** Cross-domain wiring: the only place where the proposal domain is bound to the event domain. */
@Configuration
class EventCatalogConfiguration {

	@Bean
	EventCatalog eventCatalog(EventRepository repository) {
		return id -> repository.findById(new conf.live.cfp.event.domain.EventId(id.value())).isPresent();
	}
}
