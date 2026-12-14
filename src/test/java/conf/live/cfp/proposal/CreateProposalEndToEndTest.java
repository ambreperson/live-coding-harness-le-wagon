package conf.live.cfp.proposal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import conf.live.cfp.proposal.application.port.out.ProposalRepository;
import conf.live.cfp.proposal.domain.ProposalId;
import conf.live.cfp.proposal.domain.ProposalStatus;

@SpringBootTest
@AutoConfigureMockMvc
class CreateProposalEndToEndTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private ProposalRepository repository;

	@MockitoSpyBean
	private ProposalRepository spiedRepository;

	@Test
	void aSubmittedProposalIsPersistedAsADraft() throws Exception {
		UUID eventId = createEvent();
		UUID speakerId = UUID.randomUUID();

		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("""
				{"eventId": "%s", "speakerId": "%s", "title": "Hexagonal in practice", "description": "Ports and adapters."}
				""".formatted(eventId, speakerId)).exchange();

		assertThat(result).hasStatus(HttpStatus.CREATED);
		String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");

		var stored = repository.findById(new ProposalId(UUID.fromString(id)));
		assertThat(stored).isPresent();
		assertThat(stored.get().status()).isEqualTo(ProposalStatus.DRAFT);
		assertThat(stored.get().title()).isEqualTo("Hexagonal in practice");
		assertThat(stored.get().speakerId().value()).isEqualTo(speakerId);
	}

	@Test
	void should_refuse_a_proposal_for_an_unknown_event() {
		UUID unknownEventId = UUID.randomUUID();
		UUID speakerId = UUID.randomUUID();

		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("""
				{"eventId": "%s", "speakerId": "%s", "title": "Hexagonal in practice", "description": "Ports and adapters."}
				""".formatted(unknownEventId, speakerId)).exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		verify(spiedRepository, never()).save(any());
	}

	private UUID createEvent() throws Exception {
		var result = mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Devoxx France 2027", "date": "2027-04-15", "cfpDeadline": "2027-01-31"}
				""").exchange();
		assertThat(result).hasStatus(HttpStatus.CREATED);
		return UUID.fromString(JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
	}
}
