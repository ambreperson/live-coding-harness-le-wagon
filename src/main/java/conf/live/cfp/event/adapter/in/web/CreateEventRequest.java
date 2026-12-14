package conf.live.cfp.event.adapter.in.web;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import conf.live.cfp.event.application.port.in.CreateEventCommand;

/** Field presence is checked here to report every missing field at once; business rules stay in the domain. */
record CreateEventRequest(@NotBlank String name, @NotNull LocalDate date, @NotNull LocalDate cfpDeadline) {

	CreateEventCommand toCommand() {
		return new CreateEventCommand(name, date, cfpDeadline);
	}
}
