package esprit.canditature.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

/**
 * Response of the API.
 * - list / update: only the ids (candidate and job are null and omitted from the JSON)
 * - detail / create: candidate and job are filled (data fetched through Feign)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApplicationResponse(Long id, Long candidateId, Long jobId,
                                  String motivation, LocalDate applicationDate,
                                  Candidate candidate, JobResponse job) {
}