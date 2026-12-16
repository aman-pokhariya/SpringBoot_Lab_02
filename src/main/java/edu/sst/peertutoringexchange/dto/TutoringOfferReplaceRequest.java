package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record TutoringOfferReplaceRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @Positive Long ownerId,
        @NotNull List<@NotBlank @Size(max = 50) String> tags
) {
}
