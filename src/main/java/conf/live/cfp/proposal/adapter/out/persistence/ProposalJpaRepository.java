package conf.live.cfp.proposal.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ProposalJpaRepository extends JpaRepository<ProposalJpaEntity, UUID> {
}
