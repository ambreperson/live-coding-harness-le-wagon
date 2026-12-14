package conf.live.cfp.proposal.application;

import java.time.Clock;

import conf.live.cfp.proposal.application.port.in.CreateProposalCommand;
import conf.live.cfp.proposal.application.port.in.CreateProposalUseCase;
import conf.live.cfp.proposal.application.port.out.ProposalRepository;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;

public class CreateProposalService implements CreateProposalUseCase {

	private final ProposalRepository repository;
	private final Clock clock;

	public CreateProposalService(ProposalRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	@Override
	public Proposal create(CreateProposalCommand command) {
		Proposal proposal = Proposal.create(ProposalId.generate(), command.conferenceId(), command.speakerId(),
				command.title(), command.description(), clock.instant());
		return repository.save(proposal);
	}
}
