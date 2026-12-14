package conf.live.cfp.event.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import conf.live.cfp.event.application.port.out.EventRepository;
import conf.live.cfp.event.domain.Event;
import conf.live.cfp.event.domain.EventId;

@Component
class EventPersistenceAdapter implements EventRepository {

	private final EventJpaRepository jpaRepository;

	EventPersistenceAdapter(EventJpaRepository jpaRepository) {
		this.jpaRepository = jpaRepository;
	}

	@Override
	public Event save(Event event) {
		jpaRepository.save(toEntity(event));
		return event;
	}

	@Override
	public List<Event> findAll() {
		return jpaRepository.findAll().stream().map(EventPersistenceAdapter::toDomain).toList();
	}

	@Override
	public Optional<Event> findById(EventId id) {
		return jpaRepository.findById(id.value()).map(EventPersistenceAdapter::toDomain);
	}

	private static EventJpaEntity toEntity(Event event) {
		return new EventJpaEntity(event.id().value(), event.name(), event.date(), event.cfpDeadline());
	}

	private static Event toDomain(EventJpaEntity entity) {
		return Event.restore(new EventId(entity.getId()), entity.getName(), entity.getEventDate(),
				entity.getCfpDeadline());
	}
}
