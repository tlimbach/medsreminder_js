package de.schrebergartensolutions.medsreminder.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record ReminderState(String timeZoneId, List<ReminderSlot> slots) {

    public record ReminderSlot(int slotIndex, LocalTime time, boolean active, boolean completed,
            LocalDate reminderDate, LocalDateTime completedAt, LocalDateTime reminderSentAt) {
    }
}
