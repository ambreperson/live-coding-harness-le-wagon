package conf.live.cfp.proposal.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import conf.live.cfp.proposal.application.CreateProposalService;
import conf.live.cfp.proposal.application.port.in.CreateProposalUseCase;
import conf.live.cfp.proposal.application.port.out.EventCatalog;
import conf.live.cfp.proposal.application.port.out.ProposalRepository;

/** Composition root of the proposal domain: the only place where use cases are bound to their adapters. */
@Configuration
class ProposalConfiguration {

	@Bean
	CreateProposalUseCase createProposalUseCase(ProposalRepository repository, Clock clock) {
		// TEMPORARY: every event is considered known until the event domain is integrated (Phase 6).
		EventCatalog eventCatalog = id -> true;
		return new CreateProposalService(repository, eventCatalog, clock);
	}
}
