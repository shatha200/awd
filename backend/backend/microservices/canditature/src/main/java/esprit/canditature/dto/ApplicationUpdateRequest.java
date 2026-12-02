package esprit.canditature.dto;

import java.time.LocalDate;

/** Body of PUT /applications/{id}: only the fields provided are changed. */
public record ApplicationUpdateRequest(String motivation, LocalDate applicationDate) {
}