package conf.live.cfp.proposal.application;

import java.time.Clock;

import conf.live.cfp.proposal.application.port.in.CreateProposalCommand;
import conf.live.cfp.proposal.application.port.in.CreateProposalUseCase;
import conf.live.cfp.proposal.application.port.out.EventCatalog;
import conf.live.cfp.proposal.application.port.out.ProposalRepository;
import conf.live.cfp.proposal.domain.InvalidProposalException;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;

public class CreateProposalService implements CreateProposalUseCase {

	private final ProposalRepository repository;
	private final EventCatalog eventCatalog;
	private final Clock clock;

	public CreateProposalService(ProposalRepository repository, EventCatalog eventCatalog, Clock clock) {
		this.repository = repository;
		this.eventCatalog = eventCatalog;
		this.clock = clock;
	}

	@Override
	public Proposal create(CreateProposalCommand command) {
		if (!eventCatalog.exists(command.eventId())) {
			throw new InvalidProposalException("event not found");
		}
		Proposal proposal = Proposal.create(ProposalId.generate(), command.eventId(), command.speakerId(),
				command.title(), command.description(), clock.instant());
		return repository.save(proposal);
	}
}
