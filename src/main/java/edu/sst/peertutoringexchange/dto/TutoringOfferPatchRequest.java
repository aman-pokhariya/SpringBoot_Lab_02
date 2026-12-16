package edu.sst.peertutoringexchange.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.*;

import java.util.List;

// Missing fields stay null. A JSON null is rejected before the service runs.
public class TutoringOfferPatchRequest {
    @JsonSetter(nulls = Nulls.FAIL)
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 160)
    public String title;

    @JsonSetter(nulls = Nulls.FAIL)
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 2000)
    public String description;

    @JsonSetter(nulls = Nulls.FAIL)
    @Positive
    public Long ownerId;

    @JsonSetter(nulls = Nulls.FAIL)
    public List<@NotBlank @Size(max = 50) String> tags;
}
