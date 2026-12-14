package conf.live.cfp.event.domain;

import java.time.LocalDate;

public final class Event {

	private final EventId id;
	private final String name;
	private final LocalDate date;
	private final LocalDate cfpDeadline;

	private Event(EventId id, String name, LocalDate date, LocalDate cfpDeadline) {
		this.id = id;
		this.name = name;
		this.date = date;
		this.cfpDeadline = cfpDeadline;
	}

	/** Rebuilds an event from its persisted state, without replaying creation rules. */
	public static Event restore(EventId id, String name, LocalDate date, LocalDate cfpDeadline) {
		return new Event(id, name, date, cfpDeadline);
	}

	/** Creates a new event, enforcing the creation invariants. Placeholder until Phase 1. */
	public static Event create(EventId id, String name, LocalDate date, LocalDate cfpDeadline) {
		throw new UnsupportedOperationException("Phase 1");
	}

	public EventId id() {
		return id;
	}

	public String name() {
		return name;
	}

	public LocalDate date() {
		return date;
	}

	public LocalDate cfpDeadline() {
		return cfpDeadline;
	}
}
