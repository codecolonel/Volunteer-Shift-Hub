package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record VolunteerShiftPatchRequest(
        String title,
        String description,
        List<@NotBlank(message = "Cause tag cannot be blank") String> causeTags,
        Long ownerId
) {
}
