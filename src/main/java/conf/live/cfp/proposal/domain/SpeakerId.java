package conf.live.cfp.proposal.domain;

import java.util.UUID;

/** Reference to a speaker, which is owned by another domain. */
public record SpeakerId(UUID value) {

	public SpeakerId {
		if (value == null) {
			throw new InvalidProposalException("speaker id is required");
		}
	}
}
