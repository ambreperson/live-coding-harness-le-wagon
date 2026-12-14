package conf.live.cfp.proposal.application.port.out;

import java.util.Optional;

import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;

public interface ProposalRepository {

	Proposal save(Proposal proposal);

	Optional<Proposal> findById(ProposalId id);
}
