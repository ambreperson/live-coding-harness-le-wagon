package conf.live.cfp.proposal.adapter.in.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import conf.live.cfp.proposal.application.port.in.CreateProposalCommand;
import conf.live.cfp.proposal.domain.ConferenceId;
import conf.live.cfp.proposal.domain.SpeakerId;

/** Field presence is checked here to report every missing field at once; business rules (lengths...) stay in the domain. */
record CreateProposalRequest(@NotNull UUID conferenceId, @NotNull UUID speakerId, @NotBlank String title,
		@NotBlank String description) {

	CreateProposalCommand toCommand() {
		return new CreateProposalCommand(new ConferenceId(conferenceId), new SpeakerId(speakerId), title, description);
	}
}
