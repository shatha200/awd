package esprit.canditature.controller;

import esprit.canditature.client.CandidatClient;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdateRequest;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.Candidate;
import esprit.canditature.service.CandidatureService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/candidature")
public class CandidatureController {

    private final CandidatureService service;
    private final CandidatClient candidatClient;

    public CandidatureController(CandidatureService service, CandidatClient candidatClient) {
        this.service = service;
        this.candidatClient = candidatClient;
    }

    // Demo endpoint from the Atelier: candidature -> candidat
    @GetMapping("/candidat/{id}")
    public Candidate getCandidat(@PathVariable("id") Long id) {
        return candidatClient.findById(id);
    }

    @GetMapping("/applications")
    public List<ApplicationResponse> list(@RequestParam(required = false) Long candidateId,
                                          @RequestParam(required = false) Long jobId) {
        return service.search(candidateId, jobId);
    }

    @GetMapping("/applications/{id}")
    public ApplicationResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping("/applications")
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody CandidatureRequest request) {
        ApplicationResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/applications/{id}")
    public ApplicationResponse update(@PathVariable Long id,
                                      @RequestBody ApplicationUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/applications/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}