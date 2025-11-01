package de.schrebergartensolutions.medsreminder.web.dto;

import jakarta.validation.constraints.NotBlank;

public record RemoveSubscriptionRequest(@NotBlank String endpoint) {
}
