package conf.live.cfp.proposal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

	@Test
	void aSubmittedProposalIsPersistedAsADraft() throws Exception {
		UUID conferenceId = UUID.randomUUID();
		UUID speakerId = UUID.randomUUID();

		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("""
				{"conferenceId": "%s", "speakerId": "%s", "title": "Hexagonal in practice", "description": "Ports and adapters."}
				""".formatted(conferenceId, speakerId)).exchange();

		assertThat(result).hasStatus(HttpStatus.CREATED);
		String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");

		var stored = repository.findById(new ProposalId(UUID.fromString(id)));
		assertThat(stored).isPresent();
		assertThat(stored.get().status()).isEqualTo(ProposalStatus.DRAFT);
		assertThat(stored.get().title()).isEqualTo("Hexagonal in practice");
		assertThat(stored.get().speakerId().value()).isEqualTo(speakerId);
	}
}
