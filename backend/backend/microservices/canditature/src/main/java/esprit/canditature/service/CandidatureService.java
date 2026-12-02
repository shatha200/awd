package esprit.canditature.service;

import esprit.canditature.client.CandidatClient;
import esprit.canditature.client.JobClient;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdateRequest;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.entity.Application;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import feign.codec.DecodeException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class CandidatureService {

    private final ApplicationRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public CandidatureService(ApplicationRepository repository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    // List: ids only (enriching would cost 2 Feign calls per row)
    @Transactional(readOnly = true)
    public List<ApplicationResponse> search(Long candidateId, Long jobId) {
        List<Application> result;
        if (candidateId != null && jobId != null) {
            result = repository.findByCandidateIdAndJobId(candidateId, jobId);
        } else if (candidateId != null) {
            result = repository.findByCandidateId(candidateId);
        } else if (jobId != null) {
            result = repository.findByJobId(jobId);
        } else {
            result = repository.findAll();
        }
        return result.stream().map(a -> toResponse(a, null, null)).toList();
    }

    // Detail: 2 Feign calls, deliberately outside a transaction
    public ApplicationResponse findById(Long id) {
        Application a = getOrThrow(id);
        Candidate candidate = fetchCandidate(a.getCandidateId());
        JobResponse job = fetchJob(a.getJobId());
        return toResponse(a, candidate, job);
    }

    // Create: five checks, cheap local ones first
    public ApplicationResponse create(CandidatureRequest request) {
        LocalDate date = request.applicationDate() != null
                ? request.applicationDate() : LocalDate.now();

        // Rule 5 (local): date not in the future -> 400
        if (date.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "applicationDate ne peut pas etre dans le futur");
        }

        // Rule 4 (local): no duplicate -> 409
        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le candidat " + request.candidateId() + " a deja postule au job " + request.jobId());
        }

        // Rule 1 (Feign): candidate exists -> 404
        Candidate candidate = fetchCandidate(request.candidateId());

        // Rules 2 and 3 (Feign): job exists and is available
        JobResponse job = fetchJob(request.jobId());
        if (!Boolean.TRUE.equals(job.available())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le job " + request.jobId() + " n'est plus disponible");
        }

        try {
            Application saved = repository.save(new Application(
                    request.candidateId(), request.jobId(), request.motivation(), date));
            // candidate and job are already fetched: no extra Feign call
            return toResponse(saved, candidate, job);
        } catch (DataIntegrityViolationException e) {
            // two simultaneous requests: the unique constraint decides
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le candidat " + request.candidateId() + " a deja postule au job " + request.jobId());
        }
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationUpdateRequest request) {
        Application a = getOrThrow(id);
        if (request.applicationDate() != null) {
            if (request.applicationDate().isAfter(LocalDate.now())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "applicationDate ne peut pas etre dans le futur");
            }
            a.setApplicationDate(request.applicationDate());
        }
        if (request.motivation() != null) {
            if (request.motivation().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "motivation ne peut pas etre vide");
            }
            a.setMotivation(request.motivation());
        }
        return toResponse(repository.save(a), null, null);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    // ---------- Remote calls: translate Feign errors into HTTP codes ----------

    private Candidate fetchCandidate(Long id) {
        try {
            return candidatClient.findById(id);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat introuvable : " + id);
        } catch (DecodeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Reponse illisible de CANDIDAT");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service CANDIDAT indisponible");
        }
    }

    private JobResponse fetchJob(Long id) {
        try {
            return jobClient.findById(id);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job introuvable : " + id);
        } catch (DecodeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Reponse illisible de JOB");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service JOB indisponible");
        }
    }

    // ---------- Utilities ----------

    private Application getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Candidature introuvable : " + id));
    }

    private ApplicationResponse toResponse(Application a, Candidate candidate, JobResponse job) {
        return new ApplicationResponse(a.getId(), a.getCandidateId(), a.getJobId(),
                a.getMotivation(), a.getApplicationDate(), candidate, job);
    }
}