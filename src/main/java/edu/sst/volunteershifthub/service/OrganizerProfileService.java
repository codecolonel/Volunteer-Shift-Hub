package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileService(OrganizerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        repository.findByEmailIgnoreCase(request.email().trim())
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists");
                });

        OrganizerProfile profile = new OrganizerProfile();
        profile.setName(request.name().trim());
        profile.setEmail(request.email().trim());
        profile.setMission(request.mission().trim());
        profile.setCauses(normalizeTags(request.causes()));

        return toResponse(repository.save(profile));
    }

    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getOrThrow(id);
        String normalizedEmail = request.email().trim();

        repository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists");
                });

        profile.setName(request.name().trim());
        profile.setEmail(normalizedEmail);
        profile.setMission(request.mission().trim());
        profile.setCauses(normalizeTags(request.causes()));

        return toResponse(repository.save(profile));
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getOrThrow(id);

        if (request.name() != null) {
            String trimmed = request.name().trim();
            if (trimmed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Organization name cannot be blank");
            }
            profile.setName(trimmed);
        }

        if (request.email() != null) {
            String trimmed = request.email().trim();
            if (trimmed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email cannot be blank");
            }
            repository.findByEmailIgnoreCase(trimmed)
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists");
                    });
            profile.setEmail(trimmed);
        }

        if (request.mission() != null) {
            String trimmed = request.mission().trim();
            if (trimmed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mission cannot be blank");
            }
            profile.setMission(trimmed);
        }

        if (request.causes() != null) {
            List<String> normalized = normalizeTags(request.causes());
            if (normalized.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Causes cannot be empty");
            }
            profile.setCauses(normalized);
        }

        return toResponse(repository.save(profile));
    }

    public List<OrganizerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search tag is required");
        }
        return repository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organizer profile not found"));
    }

    private List<String> normalizeTags(List<String> tags) {
        return tags.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getMission(),
                List.copyOf(profile.getCauses())
        );
    }
}
