package conf.live.cfp.event.domain;

import java.time.LocalDate;

public final class Event {

	public static final int NAME_MAX_LENGTH = 150;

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

	/** Creates a new event, enforcing the creation invariants. */
	public static Event create(EventId id, String name, LocalDate date, LocalDate cfpDeadline) {
		if (id == null) {
			throw new InvalidEventException("event id is required");
		}
		if (name == null || name.isBlank()) {
			throw new InvalidEventException("event name is required");
		}
		if (date == null) {
			throw new InvalidEventException("event date is required");
		}
		if (cfpDeadline == null) {
			throw new InvalidEventException("CFP deadline is required");
		}
		if (cfpDeadline.isAfter(date)) {
			throw new InvalidEventException("CFP deadline must not be after the event date");
		}
		String trimmed = name.strip();
		if (trimmed.length() > NAME_MAX_LENGTH) {
			throw new InvalidEventException("event name must not exceed " + NAME_MAX_LENGTH + " characters");
		}
		return new Event(id, trimmed, date, cfpDeadline);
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
