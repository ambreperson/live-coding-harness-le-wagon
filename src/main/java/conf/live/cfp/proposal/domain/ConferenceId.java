package conf.live.cfp.proposal.domain;

import java.util.UUID;

/** Reference to a conference, which is owned by another domain. */
public record ConferenceId(UUID value) {

	public ConferenceId {
		if (value == null) {
			throw new InvalidProposalException("conference id is required");
		}
	}
}
