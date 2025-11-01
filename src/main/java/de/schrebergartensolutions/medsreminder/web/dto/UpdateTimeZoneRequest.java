package de.schrebergartensolutions.medsreminder.web.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateTimeZoneRequest(@NotBlank String timeZoneId) {
}
