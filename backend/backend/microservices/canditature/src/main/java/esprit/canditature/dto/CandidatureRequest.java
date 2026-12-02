package esprit.canditature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Body of POST /candidature/applications. applicationDate is optional (today by default). */
public record CandidatureRequest(@org.jetbrains.annotations.NotNull Long candidateId,
                                 @NotNull Long jobId,
                                 @NotBlank String motivation,
                                 LocalDate applicationDate) {
}