package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TutoringOfferService {
    private final TutoringOfferRepository offers;
    private final TutorProfileRepository profiles;

    public TutoringOfferService(TutoringOfferRepository offers, TutorProfileRepository profiles) {
        this.offers = offers;
        this.profiles = profiles;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        return writeOffer(new TutoringOffer(), request.title(), request.description(), request.ownerId(), request.tags());
    }

    public List<TutoringOfferResponse> findAll() {
        return offers.findAll().stream().map(this::toResponse).toList();
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(requireOffer(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        return writeOffer(requireOffer(id), request.title(), request.description(), request.ownerId(), request.tags());
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = requireOffer(id);
        if (request.ownerId != null) offer.setOwner(requireOwner(request.ownerId));
        if (request.title != null) offer.setTitle(request.title.strip());
        if (request.description != null) offer.setDescription(request.description.strip());
        if (request.tags != null) offer.setTags(Tags.normalize(request.tags));
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        return offers.findDistinctByTag(tag.strip()).stream().map(this::toResponse).toList();
    }

    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        requireOwner(ownerId);
        return offers.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private TutoringOffer requireOffer(Long id) {
        return offers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer not found"));
    }

    private TutorProfile requireOwner(Long ownerId) {
        return profiles.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tutor not found"));
    }

    private TutoringOfferResponse writeOffer(TutoringOffer offer, String title, String description,
                                             Long ownerId, List<String> tags) {
        offer.setOwner(requireOwner(ownerId));
        offer.setTitle(title.strip());
        offer.setDescription(description.strip());
        offer.setTags(Tags.normalize(tags));
        return toResponse(offers.save(offer));
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(offer.getId(), offer.getTitle(), offer.getDescription(),
                offer.getOwner().getId(), offer.getTags().stream().sorted().toList());
    }
}
