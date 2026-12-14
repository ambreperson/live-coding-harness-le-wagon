package conf.live.cfp.proposal.application.port.in;

import conf.live.cfp.proposal.domain.Proposal;

public interface CreateProposalUseCase {

	Proposal create(CreateProposalCommand command);
}
