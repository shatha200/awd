package esprit.canditature.dto;
import java.time.LocalDate;

    /** Full response: the application + the candidate + the job. */
    public record CandidatureResponse(Long id, String motivation, LocalDate applicationDate,
                                      Candidate candidate, JobResponse job) {
    }

