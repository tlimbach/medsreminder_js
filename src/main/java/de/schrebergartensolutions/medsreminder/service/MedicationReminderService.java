package de.schrebergartensolutions.medsreminder.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import de.schrebergartensolutions.medsreminder.data.MedicationReminderSlotRepository;
import de.schrebergartensolutions.medsreminder.entities.Device;
import de.schrebergartensolutions.medsreminder.entities.MedicationReminderSlot;

@Service
public class MedicationReminderService {

  public static final int MAX_SLOTS = 3;
  private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

  private final Logger logger = LoggerFactory.getLogger(getClass());
  private final MedicationReminderSlotRepository slotRepository;
  private final DeviceService deviceService;
  private final WebPushService webPushService;

  public MedicationReminderService(MedicationReminderSlotRepository slotRepository, DeviceService deviceService,
      WebPushService webPushService) {
    this.slotRepository = slotRepository;
    this.deviceService = deviceService;
    this.webPushService = webPushService;
  }

  @Transactional
  public ReminderState loadCurrentState(Device device) {
    ZoneId zone = resolveZone(device);
    List<MedicationReminderSlot> slots = ensureSlots(device, zone);
    LocalDate today = ZonedDateTime.now(zone).toLocalDate();
    boolean updated = false;
    for (MedicationReminderSlot slot : slots) {
      updated |= ensureReminderDate(slot, today);
    }
    if (updated) {
      slotRepository.flush();
    }
    return toState(device, zone, slots);
  }

  @Transactional
  public ReminderState updateSlotTime(Device device, int slotIndex, LocalTime time) {
    ZoneId zone = resolveZone(device);
    List<MedicationReminderSlot> slots = ensureSlots(device, zone);
    MedicationReminderSlot slot = findSlot(slots, slotIndex);
    LocalTime oldTime = slot.getSlotTime();
    if (time == null) {
      slot.setSlotTime(null);
      slot.setCompletedAt(null);
      slot.setReminderSentAt(null);
    } else {
      if (!time.equals(oldTime)) {
        slot.setCompletedAt(null);
        slot.setReminderSentAt(null);
      }
      slot.setSlotTime(time);
      ensureReminderDate(slot, ZonedDateTime.now(zone).toLocalDate());
    }
    slotRepository.save(slot);
    return toState(device, zone, slots);
  }

  @Transactional
  public ReminderState setSlotCompleted(Device device, int slotIndex, boolean completed) {
    ZoneId zone = resolveZone(device);
    List<MedicationReminderSlot> slots = ensureSlots(device, zone);
    MedicationReminderSlot slot = findSlot(slots, slotIndex);
    LocalDate today = ZonedDateTime.now(zone).toLocalDate();
    ensureReminderDate(slot, today);
    if (completed) {
      LocalDateTime completedAt = ZonedDateTime.now(zone).toLocalDateTime();
      slot.setCompletedAt(completedAt);
    } else {
      slot.setCompletedAt(null);
      slot.setReminderSentAt(null);
    }
    slotRepository.save(slot);
    return toState(device, zone, slots);
  }

  @Transactional
  public void updateDeviceTimeZone(Device device, String zoneId) {
    deviceService.updateTimeZone(device, zoneId);
  }

  @Transactional
  public void processDueReminders() {
    List<MedicationReminderSlot> slots = slotRepository.findAll();
    if (slots.isEmpty()) {
      return;
    }
    for (MedicationReminderSlot slot : slots) {
      processSlot(slot);
    }
  }

  private void processSlot(MedicationReminderSlot slot) {
    Device device = slot.getDevice();
    ZoneId zone = resolveZone(device);
    LocalDate today = ZonedDateTime.now(zone).toLocalDate();
    boolean changed = ensureReminderDate(slot, today);

    LocalTime slotTime = slot.getSlotTime();
    if (slotTime == null) {
      if (changed) {
        slotRepository.save(slot);
      }
      return;
    }
    ZonedDateTime now = ZonedDateTime.now(zone);
    ZonedDateTime dueTime = ZonedDateTime.of(today, slotTime, zone);
    if (slot.getCompletedAt() != null) {
      if (changed) {
        slotRepository.save(slot);
      }
      return;
    }
    if (slot.getReminderSentAt() != null) {
      if (changed) {
        slotRepository.save(slot);
      }
      return;
    }
    if (!now.isBefore(dueTime)) {
      sendReminder(device, slot);
      slot.setReminderSentAt(now.toLocalDateTime());
      slotRepository.save(slot);
      logger.info("Dispatched reminder for device {} slot {} at {}", device.getPublicId(), slot.getSlotIndex(),
          slotTime);
      List<MedicationReminderSlot> refreshedSlots = ensureSlots(device, zone);
    } else if (changed) {
      slotRepository.save(slot);
    }
  }

  private void sendReminder(Device device, MedicationReminderSlot slot) {
    LocalTime time = slot.getSlotTime();
    String formattedTime = time != null ? time.format(TIME_FORMAT) : "unbekannt";
    String body = "Zeit für deine Medikamente um %s.".formatted(formattedTime);
    String context = "Slot %d — %s".formatted(slot.getSlotIndex(), formattedTime);
    webPushService.sendNotificationToDevice(device.getId(), info -> {
      Map<String, Object> options = new HashMap<>();
      options.put("body", body);
      Map<String, Object> data = new HashMap<>();
      data.put("message", body);
      data.put("context", context);
      data.put("defaultTarget",
          "/?message=" + ReminderNotificationUrlEncoder.encode(body)
              + "&context=" + ReminderNotificationUrlEncoder.encode(context));
      options.put("data", data);
      return webPushService.createMessage("Meds-Reminder", options);
    });
  }

  private List<MedicationReminderSlot> ensureSlots(Device device, ZoneId zone) {
    List<MedicationReminderSlot> slots = new ArrayList<>(
        slotRepository.findByDeviceIdOrderBySlotIndexAsc(device.getId()));
    LocalDate today = ZonedDateTime.now(zone).toLocalDate();
    if (slots.size() < MAX_SLOTS) {
      List<Integer> existingIndices = slots.stream()
          .map(MedicationReminderSlot::getSlotIndex)
          .toList();
      for (int index = 1; index <= MAX_SLOTS; index++) {
        if (!existingIndices.contains(index)) {
          MedicationReminderSlot slot = new MedicationReminderSlot(device, index);
          slot.resetForDate(today);
          slotRepository.save(slot);
          slots.add(slot);
        }
      }
    }
    slots.sort(Comparator.comparingInt(MedicationReminderSlot::getSlotIndex));
    return slots;
  }

  private boolean ensureReminderDate(MedicationReminderSlot slot, LocalDate targetDate) {
    if (slot.getCurrentReminderDate() == null || !slot.getCurrentReminderDate().equals(targetDate)) {
      slot.resetForDate(targetDate);
      return true;
    }
    return false;
  }

  private ReminderState toState(Device device, ZoneId zone, List<MedicationReminderSlot> slots) {
    List<ReminderState.ReminderSlot> slotViews = slots.stream()
        .sorted(Comparator.comparingInt(MedicationReminderSlot::getSlotIndex))
        .map(slot -> new ReminderState.ReminderSlot(
            slot.getSlotIndex(),
            slot.getSlotTime(),
            slot.getSlotTime() != null,
            slot.getCompletedAt() != null,
            slot.getCurrentReminderDate(),
            slot.getCompletedAt(),
            slot.getReminderSentAt()))
        .toList();
    return new ReminderState(zone.getId(), slotViews);
  }

  private MedicationReminderSlot findSlot(List<MedicationReminderSlot> slots, int slotIndex) {
    Optional<MedicationReminderSlot> slot = slots.stream()
        .filter(s -> s.getSlotIndex() == slotIndex)
        .findFirst();
    if (slot.isPresent()) {
      return slot.get();
    }
    throw new IllegalArgumentException("Unknown slot index " + slotIndex);
  }

  private ZoneId resolveZone(Device device) {
    String stored = device.getTimeZoneId();
    if (stored != null && !stored.isBlank()) {
      try {
        return ZoneId.of(stored);
      } catch (DateTimeException ex) {
        logger.warn("Invalid timezone '{}' for device {}, falling back to system default.", stored,
            device.getPublicId());
      }
    }
    return ZoneId.systemDefault();
  }

  /**
   * Utility to URL encode strings without bringing numeric dependencies into the
   * service API.
   */
  private static final class ReminderNotificationUrlEncoder {
    private ReminderNotificationUrlEncoder() {
    }

    private static String encode(String value) {
      return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
  }
}
