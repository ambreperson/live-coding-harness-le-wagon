package conf.live.cfp.proposal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import conf.live.cfp.proposal.application.port.in.CreateProposalCommand;
import conf.live.cfp.proposal.domain.ConferenceId;
import conf.live.cfp.proposal.domain.InvalidProposalException;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalStatus;
import conf.live.cfp.proposal.domain.SpeakerId;

class CreateProposalServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-14T08:00:00Z");

	private final InMemoryProposalRepository repository = new InMemoryProposalRepository();
	private CreateProposalService service;

	@BeforeEach
	void setUp() {
		service = new CreateProposalService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
	}

	@Test
	void createsAndStoresADraftProposal() {
		var command = new CreateProposalCommand(new ConferenceId(UUID.randomUUID()), new SpeakerId(UUID.randomUUID()),
				"Hexagonal in practice", "A talk about ports and adapters.");

		Proposal created = service.create(command);

		assertThat(created.id()).isNotNull();
		assertThat(created.status()).isEqualTo(ProposalStatus.DRAFT);
		assertThat(created.createdAt()).isEqualTo(NOW);
		assertThat(created.title()).isEqualTo("Hexagonal in practice");
		assertThat(repository.findById(created.id())).contains(created);
	}

	@Test
	void generatesADistinctIdForEachProposal() {
		var command = new CreateProposalCommand(new ConferenceId(UUID.randomUUID()), new SpeakerId(UUID.randomUUID()),
				"Title", "Description");

		Proposal first = service.create(command);
		Proposal second = service.create(command);

		assertThat(first.id()).isNotEqualTo(second.id());
		assertThat(repository.count()).isEqualTo(2);
	}

	@Test
	void storesNothingWhenTheProposalIsInvalid() {
		var command = new CreateProposalCommand(new ConferenceId(UUID.randomUUID()), new SpeakerId(UUID.randomUUID()),
				" ", "Description");

		assertThatThrownBy(() -> service.create(command)).isInstanceOf(InvalidProposalException.class);
		assertThat(repository.count()).isZero();
	}
}
