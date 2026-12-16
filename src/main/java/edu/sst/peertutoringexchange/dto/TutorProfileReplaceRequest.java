package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record TutorProfileReplaceRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 2000) String bio,
        @NotNull List<@NotBlank @Size(max = 50) String> tags
) {
}
