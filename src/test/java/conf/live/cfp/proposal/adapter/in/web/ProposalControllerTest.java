package conf.live.cfp.proposal.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import conf.live.cfp.proposal.application.port.in.CreateProposalCommand;
import conf.live.cfp.proposal.application.port.in.CreateProposalUseCase;
import conf.live.cfp.proposal.domain.ConferenceId;
import conf.live.cfp.proposal.domain.InvalidProposalException;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;
import conf.live.cfp.proposal.domain.SpeakerId;

@WebMvcTest(ProposalController.class)
class ProposalControllerTest {

	private static final UUID PROPOSAL_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
	private static final UUID CONFERENCE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
	private static final UUID SPEAKER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
	private static final Instant NOW = Instant.parse("2026-12-14T08:00:00Z");

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CreateProposalUseCase createProposal;

	@Test
	void createsAProposalAndReturns201WithLocation() {
		given(createProposal.create(any())).willReturn(Proposal.create(new ProposalId(PROPOSAL_ID),
				new ConferenceId(CONFERENCE_ID), new SpeakerId(SPEAKER_ID), "Hexagonal in practice",
				"A talk about ports and adapters.", NOW));

		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("""
				{
				  "conferenceId": "%s",
				  "speakerId": "%s",
				  "title": "Hexagonal in practice",
				  "description": "A talk about ports and adapters."
				}
				""".formatted(CONFERENCE_ID, SPEAKER_ID)).exchange();

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(result).headers().hasValue("Location", "http://localhost/proposals/" + PROPOSAL_ID);
		assertThat(result).bodyJson().extractingPath("$.id").isEqualTo(PROPOSAL_ID.toString());
		assertThat(result).bodyJson().extractingPath("$.conferenceId").isEqualTo(CONFERENCE_ID.toString());
		assertThat(result).bodyJson().extractingPath("$.speakerId").isEqualTo(SPEAKER_ID.toString());
		assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Hexagonal in practice");
		assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("DRAFT");
		assertThat(result).bodyJson().extractingPath("$.createdAt").isEqualTo("2026-12-14T08:00:00Z");

		ArgumentCaptor<CreateProposalCommand> command = ArgumentCaptor.forClass(CreateProposalCommand.class);
		verify(createProposal).create(command.capture());
		assertThat(command.getValue()).isEqualTo(new CreateProposalCommand(new ConferenceId(CONFERENCE_ID),
				new SpeakerId(SPEAKER_ID), "Hexagonal in practice", "A talk about ports and adapters."));
	}

	@Test
	void rejectsMissingFieldsWith400AndListsEachOne() {
		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("{}").exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(result).bodyJson().extractingPath("$.errors.conferenceId").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.errors.speakerId").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.errors.title").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.errors.description").isNotNull();
		verifyNoInteractions(createProposal);
	}

	@Test
	void rejectsMalformedIdentifierWith400() {
		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("""
				{"conferenceId": "not-a-uuid", "speakerId": "%s", "title": "T", "description": "D"}
				""".formatted(SPEAKER_ID)).exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		verifyNoInteractions(createProposal);
	}

	@Test
	void translatesDomainRuleViolationsInto400() {
		given(createProposal.create(any())).willThrow(new InvalidProposalException("title must not exceed 150 characters"));

		var result = mvc.post().uri("/proposals").contentType(MediaType.APPLICATION_JSON).content("""
				{"conferenceId": "%s", "speakerId": "%s", "title": "T", "description": "D"}
				""".formatted(CONFERENCE_ID, SPEAKER_ID)).exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("title must not exceed 150 characters");
	}
}
