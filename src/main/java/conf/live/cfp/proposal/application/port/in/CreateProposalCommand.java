package conf.live.cfp.proposal.application.port.in;

import conf.live.cfp.proposal.domain.ConferenceId;
import conf.live.cfp.proposal.domain.SpeakerId;

public record CreateProposalCommand(ConferenceId conferenceId, SpeakerId speakerId, String title, String description) {
}
