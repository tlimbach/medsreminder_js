package de.schrebergartensolutions.medsreminder.web.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import de.schrebergartensolutions.medsreminder.service.ReminderState;

public record ReminderStateDto(String timeZoneId, List<ReminderSlotDto> slots) {

  public static ReminderStateDto from(ReminderState state) {
    List<ReminderSlotDto> slotDtos = state.slots().stream()
        .map(ReminderSlotDto::from)
        .toList();
    return new ReminderStateDto(state.timeZoneId(), slotDtos);
  }

  public record ReminderSlotDto(int slotIndex, LocalTime time, boolean active, boolean completed,
      LocalDate reminderDate, LocalDateTime completedAt, LocalDateTime reminderSentAt) {

    public static ReminderSlotDto from(ReminderState.ReminderSlot slot) {
      return new ReminderSlotDto(slot.slotIndex(), slot.time(), slot.active(), slot.completed(),
          slot.reminderDate(), slot.completedAt(), slot.reminderSentAt());
    }
  }
}
