package conf.live.cfp.proposal.application;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import conf.live.cfp.proposal.application.port.out.ProposalRepository;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;

class InMemoryProposalRepository implements ProposalRepository {

	private final Map<ProposalId, Proposal> store = new HashMap<>();

	@Override
	public Proposal save(Proposal proposal) {
		store.put(proposal.id(), proposal);
		return proposal;
	}

	@Override
	public Optional<Proposal> findById(ProposalId id) {
		return Optional.ofNullable(store.get(id));
	}

	int count() {
		return store.size();
	}
}
