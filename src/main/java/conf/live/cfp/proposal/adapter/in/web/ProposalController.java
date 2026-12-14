package conf.live.cfp.proposal.adapter.in.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

import conf.live.cfp.proposal.application.port.in.CreateProposalUseCase;
import conf.live.cfp.proposal.domain.Proposal;

@RestController
@RequestMapping("/proposals")
class ProposalController {

	private final CreateProposalUseCase createProposal;

	ProposalController(CreateProposalUseCase createProposal) {
		this.createProposal = createProposal;
	}

	@PostMapping
	ResponseEntity<ProposalResponse> create(@Valid @RequestBody CreateProposalRequest request) {
		Proposal proposal = createProposal.create(request.toCommand());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
				.buildAndExpand(proposal.id().value()).toUri();
		return ResponseEntity.created(location).body(ProposalResponse.from(proposal));
	}
}
