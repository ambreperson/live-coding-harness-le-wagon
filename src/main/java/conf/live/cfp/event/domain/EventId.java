package conf.live.cfp.event.domain;

import java.util.UUID;

public record EventId(UUID value) {

	public EventId {
		if (value == null) {
			throw new InvalidEventException("event id is required");
		}
	}

	public static EventId generate() {
		return new EventId(UUID.randomUUID());
	}
}
