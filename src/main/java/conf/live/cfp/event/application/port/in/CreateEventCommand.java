package conf.live.cfp.event.application.port.in;

import java.time.LocalDate;

public record CreateEventCommand(String name, LocalDate date, LocalDate cfpDeadline) {
}
