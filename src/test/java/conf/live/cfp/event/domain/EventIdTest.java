package conf.live.cfp.event.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class EventIdTest {

	@Test
	void should_reject_a_null_value() {
		assertThatThrownBy(() -> new EventId(null))
				.isInstanceOf(InvalidEventException.class);
	}
}
