package conf.live.cfp.proposal.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import conf.live.cfp.proposal.domain.Proposal;
import conf.live.cfp.proposal.domain.ProposalStatus;

@Entity
@Table(name = "proposal")
class ProposalJpaEntity {

	@Id
	private UUID id;

	@Column(nullable = false)
	private UUID conferenceId;

	@Column(nullable = false)
	private UUID speakerId;

	@Column(nullable = false, length = Proposal.TITLE_MAX_LENGTH)
	private String title;

	@Column(nullable = false, length = Proposal.DESCRIPTION_MAX_LENGTH)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ProposalStatus status;

	@Column(nullable = false)
	private Instant createdAt;

	protected ProposalJpaEntity() {
	}

	ProposalJpaEntity(UUID id, UUID conferenceId, UUID speakerId, String title, String description,
			ProposalStatus status, Instant createdAt) {
		this.id = id;
		this.conferenceId = conferenceId;
		this.speakerId = speakerId;
		this.title = title;
		this.description = description;
		this.status = status;
		this.createdAt = createdAt;
	}

	UUID getId() {
		return id;
	}

	UUID getConferenceId() {
		return conferenceId;
	}

	UUID getSpeakerId() {
		return speakerId;
	}

	String getTitle() {
		return title;
	}

	String getDescription() {
		return description;
	}

	ProposalStatus getStatus() {
		return status;
	}

	Instant getCreatedAt() {
		return createdAt;
	}
}
