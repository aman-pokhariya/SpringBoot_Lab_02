package edu.sst.peertutoringexchange.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.*;

import java.util.List;

// Missing fields stay null. A JSON null is rejected before the service runs.
public class TutorProfilePatchRequest {
    @JsonSetter(nulls = Nulls.FAIL)
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 120)
    public String name;

    @JsonSetter(nulls = Nulls.FAIL)
    @Email @Size(min = 1, max = 254)
    public String email;

    @JsonSetter(nulls = Nulls.FAIL)
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 2000)
    public String bio;

    @JsonSetter(nulls = Nulls.FAIL)
    public List<@NotBlank @Size(max = 50) String> tags;
}
