package conf.live.cfp.proposal.adapter.in.web;

import java.time.Instant;
import java.util.UUID;

import conf.live.cfp.proposal.domain.Proposal;

record ProposalResponse(UUID id, UUID conferenceId, UUID speakerId, String title, String description, String status,
		Instant createdAt) {

	static ProposalResponse from(Proposal proposal) {
		return new ProposalResponse(proposal.id().value(), proposal.conferenceId().value(),
				proposal.speakerId().value(), proposal.title(), proposal.description(), proposal.status().name(),
				proposal.createdAt());
	}
}
