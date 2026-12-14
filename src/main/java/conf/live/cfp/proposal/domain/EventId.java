package conf.live.cfp.proposal.domain;

import java.util.UUID;

/** Reference to an event, owned by the event domain. */
public record EventId(UUID value) {

	public EventId {
		if (value == null) {
			throw new InvalidProposalException("conference id is required");
		}
	}
}
