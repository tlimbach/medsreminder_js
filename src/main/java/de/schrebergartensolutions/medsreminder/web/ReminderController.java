package de.schrebergartensolutions.medsreminder.web;

import java.time.LocalTime;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.schrebergartensolutions.medsreminder.entities.Device;
import de.schrebergartensolutions.medsreminder.service.DeviceService;
import de.schrebergartensolutions.medsreminder.service.MedicationReminderService;
import de.schrebergartensolutions.medsreminder.service.ReminderState;
import de.schrebergartensolutions.medsreminder.web.dto.ReminderStateDto;
import de.schrebergartensolutions.medsreminder.web.dto.SlotCompletionRequest;
import de.schrebergartensolutions.medsreminder.web.dto.SlotTimeRequest;

@RestController
@RequestMapping("/api/reminders")
@Validated
public class ReminderController {

  private final DeviceService deviceService;
  private final MedicationReminderService medicationReminderService;

  public ReminderController(DeviceService deviceService, MedicationReminderService medicationReminderService) {
    this.deviceService = deviceService;
    this.medicationReminderService = medicationReminderService;
  }

  @GetMapping("/{publicId}")
  public ReminderStateDto getReminderState(@PathVariable String publicId) {
    Device device = deviceService.requireDevice(publicId);
    ReminderState state = medicationReminderService.loadCurrentState(device);
    return ReminderStateDto.from(state);
  }

  @PutMapping("/{publicId}/slots/{slotIndex}/time")
  public ReminderStateDto updateSlotTime(@PathVariable String publicId, @PathVariable int slotIndex,
      @RequestBody SlotTimeRequest request) {
    Device device = deviceService.requireDevice(publicId);
    LocalTime time = request != null ? request.asLocalTime() : null;
    ReminderState updated = medicationReminderService.updateSlotTime(device, slotIndex, time);
    return ReminderStateDto.from(updated);
  }

  @PutMapping("/{publicId}/slots/{slotIndex}/completion")
  public ReminderStateDto updateSlotCompletion(@PathVariable String publicId, @PathVariable int slotIndex,
      @RequestBody SlotCompletionRequest request) {
    Device device = deviceService.requireDevice(publicId);
    boolean completed = request != null && request.completed();
    ReminderState updated = medicationReminderService.setSlotCompleted(device, slotIndex, completed);
    return ReminderStateDto.from(updated);
  }
}
