package conf.live.cfp.event.adapter.in.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

import conf.live.cfp.event.application.port.in.CreateEventUseCase;
import conf.live.cfp.event.domain.Event;

@RestController
@RequestMapping("/events")
class EventController {

	private final CreateEventUseCase createEvent;

	EventController(CreateEventUseCase createEvent) {
		this.createEvent = createEvent;
	}

	@PostMapping
	ResponseEntity<EventResponse> create(@Valid @RequestBody CreateEventRequest request) {
		Event event = createEvent.create(request.toCommand());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
				.buildAndExpand(event.id().value()).toUri();
		return ResponseEntity.created(location).body(EventResponse.from(event));
	}
}
