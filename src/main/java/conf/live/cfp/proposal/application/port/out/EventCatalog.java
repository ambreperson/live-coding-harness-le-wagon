package conf.live.cfp.proposal.application.port.out;

import conf.live.cfp.proposal.domain.EventId;

public interface EventCatalog {

	boolean exists(EventId id);
}
