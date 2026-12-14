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
		require(id != null, "event id is required");
		require(date != null, "event date is required");
		require(cfpDeadline != null, "CFP deadline is required");
		require(!cfpDeadline.isAfter(date), "CFP deadline must not be after the event date");
		require(name != null && !name.isBlank(), "event name is required");
		String trimmed = name.strip();
		require(trimmed.length() <= NAME_MAX_LENGTH, "event name must not exceed " + NAME_MAX_LENGTH + " characters");
		return new Event(id, trimmed, date, cfpDeadline);
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new InvalidEventException(message);
		}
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
