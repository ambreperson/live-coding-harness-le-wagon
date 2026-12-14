package conf.live.cfp.proposal.domain;

import java.util.UUID;

public record ProposalId(UUID value) {

	public ProposalId {
		if (value == null) {
			throw new InvalidProposalException("proposal id is required");
		}
	}

	public static ProposalId generate() {
		return new ProposalId(UUID.randomUUID());
	}
}
