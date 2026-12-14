package conf.live.cfp.event.adapter.out.persistence;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "event")
class EventJpaEntity {

	@Id
	private UUID id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private LocalDate eventDate;

	@Column(nullable = false)
	private LocalDate cfpDeadline;

	protected EventJpaEntity() {
	}

	EventJpaEntity(UUID id, String name, LocalDate eventDate, LocalDate cfpDeadline) {
		this.id = id;
		this.name = name;
		this.eventDate = eventDate;
		this.cfpDeadline = cfpDeadline;
	}

	UUID getId() {
		return id;
	}

	String getName() {
		return name;
	}

	LocalDate getEventDate() {
		return eventDate;
	}

	LocalDate getCfpDeadline() {
		return cfpDeadline;
	}
}
