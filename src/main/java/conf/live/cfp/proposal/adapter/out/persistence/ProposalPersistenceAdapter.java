package conf.live.cfp.proposal.adapter.out.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import conf.live.cfp.proposal.application.port.out.ProposalRepository;
import conf.live.cfp.proposal.domain.ConferenceId;
import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalId;
import conf.live.cfp.proposal.domain.SpeakerId;

@Component
class ProposalPersistenceAdapter implements ProposalRepository {

	private final ProposalJpaRepository jpaRepository;

	ProposalPersistenceAdapter(ProposalJpaRepository jpaRepository) {
		this.jpaRepository = jpaRepository;
	}

	@Override
	public Proposal save(Proposal proposal) {
		jpaRepository.save(toEntity(proposal));
		return proposal;
	}

	@Override
	public Optional<Proposal> findById(ProposalId id) {
		return jpaRepository.findById(id.value()).map(ProposalPersistenceAdapter::toDomain);
	}

	private static ProposalJpaEntity toEntity(Proposal proposal) {
		return new ProposalJpaEntity(proposal.id().value(), proposal.conferenceId().value(),
				proposal.speakerId().value(), proposal.title(), proposal.description(), proposal.status(),
				proposal.createdAt());
	}

	private static Proposal toDomain(ProposalJpaEntity entity) {
		return Proposal.restore(new ProposalId(entity.getId()), new ConferenceId(entity.getConferenceId()),
				new SpeakerId(entity.getSpeakerId()), entity.getTitle(), entity.getDescription(), entity.getStatus(),
				entity.getCreatedAt());
	}
}
