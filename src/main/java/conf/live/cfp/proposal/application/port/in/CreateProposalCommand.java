package conf.live.cfp.proposal.application.port.in;

import conf.live.cfp.proposal.domain.EventId;
import conf.live.cfp.proposal.domain.SpeakerId;

public record CreateProposalCommand(EventId eventId, SpeakerId speakerId, String title, String description) {
}
