package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class TutorProfileService {
    private final TutorProfileRepository profiles;

    public TutorProfileService(TutorProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        return writeProfile(new TutorProfile(), request.name(), request.email(), request.bio(), request.tags());
    }

    public List<TutorProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::toResponse).toList();
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(requireProfile(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        return writeProfile(requireProfile(id), request.name(), request.email(), request.bio(), request.tags());
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = requireProfile(id);
        if (request.email != null) assignEmail(profile, request.email);
        if (request.name != null) profile.setName(request.name.strip());
        if (request.bio != null) profile.setBio(request.bio.strip());
        if (request.tags != null) profile.setTags(Tags.normalize(request.tags));
        return save(profile);
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(tag.strip()).stream().map(this::toResponse).toList();
    }

    private TutorProfile requireProfile(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutor not found"));
    }

    private TutorProfileResponse writeProfile(TutorProfile profile, String name, String email,
                                             String bio, List<String> tags) {
        assignEmail(profile, email);
        profile.setName(name.strip());
        profile.setBio(bio.strip());
        profile.setTags(Tags.normalize(tags));
        return save(profile);
    }

    private void assignEmail(TutorProfile profile, String email) {
        String normalized = email.toLowerCase(Locale.ROOT);
        var existing = profiles.findByEmailIgnoreCase(normalized);
        if (existing.isPresent() && !existing.get().getId().equals(profile.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
        profile.setEmail(normalized);
    }

    private TutorProfileResponse save(TutorProfile profile) {
        try {
            TutorProfile saved = profiles.save(profile);
            // Enforce the database unique constraint even when two requests race.
            profiles.flush();
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use", ex);
        }
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getBio(), profile.getTags().stream().sorted().toList());
    }
}
