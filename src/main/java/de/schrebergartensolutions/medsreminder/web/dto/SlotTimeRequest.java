package de.schrebergartensolutions.medsreminder.web.dto;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record SlotTimeRequest(String time) {

  private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_TIME;

  @JsonIgnore
  public LocalTime asLocalTime() {
    if (time == null || time.isBlank()) {
      return null;
    }
    String candidate = time.trim();
    try {
      return LocalTime.parse(candidate, FORMATTER);
    } catch (DateTimeParseException ex) {
      if (candidate.length() == 5) { // HH:mm without seconds
        return LocalTime.parse(candidate, DateTimeFormatter.ofPattern("HH:mm"));
      }
      throw ex;
    }
  }
}
