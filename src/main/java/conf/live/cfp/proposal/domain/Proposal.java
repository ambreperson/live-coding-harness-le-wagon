package conf.live.cfp.proposal.domain;

import java.time.Instant;

public final class Proposal {

	public static final int TITLE_MAX_LENGTH = 150;
	public static final int DESCRIPTION_MAX_LENGTH = 3000;

	private final ProposalId id;
	private final ConferenceId conferenceId;
	private final SpeakerId speakerId;
	private final String title;
	private final String description;
	private final ProposalStatus status;
	private final Instant createdAt;

	private Proposal(ProposalId id, ConferenceId conferenceId, SpeakerId speakerId, String title, String description,
			ProposalStatus status, Instant createdAt) {
		this.id = id;
		this.conferenceId = conferenceId;
		this.speakerId = speakerId;
		this.title = title;
		this.description = description;
		this.status = status;
		this.createdAt = createdAt;
	}

	/** Creates a new proposal in its initial state, enforcing the creation invariants. */
	public static Proposal create(ProposalId id, ConferenceId conferenceId, SpeakerId speakerId, String title,
			String description, Instant createdAt) {
		require(id != null, "proposal id is required");
		require(conferenceId != null, "conference id is required");
		require(speakerId != null, "speaker id is required");
		require(createdAt != null, "creation date is required");
		return new Proposal(id, conferenceId, speakerId, validText("title", title, TITLE_MAX_LENGTH),
				validText("description", description, DESCRIPTION_MAX_LENGTH), ProposalStatus.DRAFT, createdAt);
	}

	/** Rebuilds a proposal from its persisted state, without replaying creation rules. */
	public static Proposal restore(ProposalId id, ConferenceId conferenceId, SpeakerId speakerId, String title,
			String description, ProposalStatus status, Instant createdAt) {
		return new Proposal(id, conferenceId, speakerId, title, description, status, createdAt);
	}

	private static String validText(String field, String value, int maxLength) {
		require(value != null && !value.isBlank(), field + " is required");
		String trimmed = value.strip();
		require(trimmed.length() <= maxLength, field + " must not exceed " + maxLength + " characters");
		return trimmed;
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new InvalidProposalException(message);
		}
	}

	public ProposalId id() {
		return id;
	}

	public ConferenceId conferenceId() {
		return conferenceId;
	}

	public SpeakerId speakerId() {
		return speakerId;
	}

	public String title() {
		return title;
	}

	public String description() {
		return description;
	}

	public ProposalStatus status() {
		return status;
	}

	public Instant createdAt() {
		return createdAt;
	}
}
