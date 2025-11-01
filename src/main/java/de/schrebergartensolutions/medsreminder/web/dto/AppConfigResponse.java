package de.schrebergartensolutions.medsreminder.web.dto;

public record AppConfigResponse(String vapidPublicKey, String pushSubject) {
}
