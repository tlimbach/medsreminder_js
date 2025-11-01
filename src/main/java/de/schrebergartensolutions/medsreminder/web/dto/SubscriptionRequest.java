package de.schrebergartensolutions.medsreminder.web.dto;

import jakarta.validation.constraints.NotBlank;

public record SubscriptionRequest(@NotBlank String endpoint, @NotBlank String p256dh, @NotBlank String auth) {
}
