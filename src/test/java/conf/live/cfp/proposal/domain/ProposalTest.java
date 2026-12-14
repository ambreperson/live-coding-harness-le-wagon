package conf.live.cfp.proposal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ProposalTest {

	private static final ProposalId ID = new ProposalId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
	private static final ConferenceId CONFERENCE_ID = new ConferenceId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
	private static final SpeakerId SPEAKER_ID = new SpeakerId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
	private static final Instant NOW = Instant.parse("2026-12-14T08:00:00Z");

	@Test
	void createsADraftProposal() {
		Proposal proposal = Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, "Hexagonal in practice", "A talk about ports and adapters.", NOW);

		assertThat(proposal.id()).isEqualTo(ID);
		assertThat(proposal.conferenceId()).isEqualTo(CONFERENCE_ID);
		assertThat(proposal.speakerId()).isEqualTo(SPEAKER_ID);
		assertThat(proposal.title()).isEqualTo("Hexagonal in practice");
		assertThat(proposal.description()).isEqualTo("A talk about ports and adapters.");
		assertThat(proposal.status()).isEqualTo(ProposalStatus.DRAFT);
		assertThat(proposal.createdAt()).isEqualTo(NOW);
	}

	@Test
	void trimsTitleAndDescription() {
		Proposal proposal = Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, "  Title  ", "  Description  ", NOW);

		assertThat(proposal.title()).isEqualTo("Title");
		assertThat(proposal.description()).isEqualTo("Description");
	}

	@Test
	void rejectsBlankTitle() {
		assertThatThrownBy(() -> Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, "   ", "Description", NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("title");
	}

	@Test
	void rejectsNullTitle() {
		assertThatThrownBy(() -> Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, null, "Description", NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("title");
	}

	@Test
	void rejectsTitleLongerThan150Characters() {
		String tooLong = "a".repeat(151);

		assertThatThrownBy(() -> Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, tooLong, "Description", NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("title");
	}

	@Test
	void acceptsTitleOfExactly150Characters() {
		Proposal proposal = Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, "a".repeat(150), "Description", NOW);

		assertThat(proposal.title()).hasSize(150);
	}

	@Test
	void rejectsBlankDescription() {
		assertThatThrownBy(() -> Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, "Title", " ", NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("description");
	}

	@Test
	void rejectsDescriptionLongerThan3000Characters() {
		String tooLong = "a".repeat(3001);

		assertThatThrownBy(() -> Proposal.create(ID, CONFERENCE_ID, SPEAKER_ID, "Title", tooLong, NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("description");
	}

	@Test
	void rejectsMissingConference() {
		assertThatThrownBy(() -> Proposal.create(ID, null, SPEAKER_ID, "Title", "Description", NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("conference");
	}

	@Test
	void rejectsMissingSpeaker() {
		assertThatThrownBy(() -> Proposal.create(ID, CONFERENCE_ID, null, "Title", "Description", NOW))
				.isInstanceOf(InvalidProposalException.class)
				.hasMessageContaining("speaker");
	}
}
