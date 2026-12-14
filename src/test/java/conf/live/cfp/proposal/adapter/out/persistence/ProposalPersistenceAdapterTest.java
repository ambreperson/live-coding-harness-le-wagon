package conf.live.cfp.proposal.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import jakarta.persistence.EntityManager;

import conf.live.cfp.proposal.domain.EventId;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;
import conf.live.cfp.proposal.domain.SpeakerId;

@DataJpaTest
@Import(ProposalPersistenceAdapter.class)
class ProposalPersistenceAdapterTest {

	@Autowired
	private ProposalPersistenceAdapter adapter;

	@Autowired
	private EntityManager entityManager;

	@Test
	void savesAndReloadsAProposal() {
		Proposal proposal = Proposal.create(ProposalId.generate(), new EventId(UUID.randomUUID()),
				new SpeakerId(UUID.randomUUID()), "Hexagonal in practice", "A talk about ports and adapters.",
				Instant.parse("2026-12-14T08:00:00Z"));

		adapter.save(proposal);
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.findById(proposal.id())).get().usingRecursiveComparison().isEqualTo(proposal);
	}

	@Test
	void should_persist_and_reload_the_event_id() {
		var eventId = new EventId(UUID.randomUUID());
		Proposal proposal = Proposal.create(ProposalId.generate(), eventId, new SpeakerId(UUID.randomUUID()),
				"Hexagonal in practice", "A talk about ports and adapters.", Instant.parse("2026-12-14T08:00:00Z"));

		adapter.save(proposal);
		entityManager.flush();
		entityManager.clear();

		assertThat(adapter.findById(proposal.id())).get().extracting(Proposal::eventId).isEqualTo(eventId);
	}

	@Test
	void returnsEmptyWhenTheProposalDoesNotExist() {
		assertThat(adapter.findById(ProposalId.generate())).isEmpty();
	}
}
